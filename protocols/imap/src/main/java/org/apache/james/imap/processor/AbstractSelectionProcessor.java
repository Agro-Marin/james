/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/

package org.apache.james.imap.processor;

import static org.apache.james.mailbox.MessageManager.MailboxMetaData.RecentMode.IGNORE;
import static org.apache.james.mailbox.MessageManager.MailboxMetaData.RecentMode.RESET;
import static org.apache.james.mailbox.MessageManager.MailboxMetaData.RecentMode.RETRIEVE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.james.events.EventBus;
import org.apache.james.imap.api.ImapConstants;
import org.apache.james.imap.api.ImapMessage;
import org.apache.james.imap.api.display.HumanReadableText;
import org.apache.james.imap.api.message.Capability;
import org.apache.james.imap.api.message.IdRange;
import org.apache.james.imap.api.message.UidRange;
import org.apache.james.imap.api.message.request.ImapRequest;
import org.apache.james.imap.api.message.response.StatusResponse;
import org.apache.james.imap.api.message.response.StatusResponse.ResponseCode;
import org.apache.james.imap.api.message.response.StatusResponseFactory;
import org.apache.james.imap.api.process.ImapSession;
import org.apache.james.imap.api.process.SearchResUtil;
import org.apache.james.imap.api.process.SelectedMailbox;
import org.apache.james.imap.main.PathConverter;
import org.apache.james.imap.message.request.AbstractMailboxSelectionRequest;
import org.apache.james.imap.message.request.AbstractMailboxSelectionRequest.ClientSpecifiedUidValidity;
import org.apache.james.imap.message.response.ExistsResponse;
import org.apache.james.imap.message.response.RecentResponse;
import org.apache.james.imap.processor.base.SelectedMailboxImpl;
import org.apache.james.mailbox.MailboxCounterCorrector;
import org.apache.james.mailbox.MailboxManager;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.MessageManager;
import org.apache.james.mailbox.MessageManager.MailboxMetaData;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.ModSeq;
import org.apache.james.mailbox.exception.InsufficientRightsException;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.exception.MailboxNotFoundException;
import org.apache.james.mailbox.model.MailboxACL;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MailboxPath;
import org.apache.james.mailbox.model.MessageRange;
import org.apache.james.mailbox.model.UidValidity;
import org.apache.james.metrics.api.MetricFactory;
import org.apache.james.util.ReactorUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fge.lambdas.Throwing;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;

import io.vavr.Tuple;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

abstract class AbstractSelectionProcessor<R extends AbstractMailboxSelectionRequest> extends AbstractMailboxProcessor<R> implements PermitEnableCapabilityProcessor {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractSelectionProcessor.class);
    private static final List<Capability> CAPS = ImmutableList.of(ImapConstants.SUPPORTS_QRESYNC, ImapConstants.SUPPORTS_CONDSTORE);

    private final StatusResponseFactory statusResponseFactory;

    private final PathConverter.Factory pathConverterFactory;
    private final boolean openReadOnly;
    private final EventBus eventBus;
    private final MailboxCounterCorrector mailboxCounterCorrector;

    public AbstractSelectionProcessor(Class<R> acceptableClass, MailboxManager mailboxManager, StatusResponseFactory statusResponseFactory, PathConverter.Factory pathConverterFactory, boolean openReadOnly,
                                      MetricFactory metricFactory, EventBus eventBus, MailboxCounterCorrector mailboxCounterCorrector) {
        super(acceptableClass, mailboxManager, statusResponseFactory, metricFactory);
        this.statusResponseFactory = statusResponseFactory;
        this.pathConverterFactory = pathConverterFactory;
        this.openReadOnly = openReadOnly;

        this.eventBus = eventBus;
        this.mailboxCounterCorrector = mailboxCounterCorrector;
    }

    @Override
    protected Mono<Void> processRequestReactive(R request, ImapSession session, Responder responder) {
        String mailboxName = request.getMailboxName();
        MailboxPath fullMailboxPath = pathConverterFactory.forSession(session).buildFullPath(mailboxName);

        return respond(session, fullMailboxPath, request, responder)
            .onErrorResume(e -> session.deselect().then(Mono.error(e)))
            .onErrorResume(MailboxNotFoundException.class, e -> {
                responder.respond(statusResponseFactory.taggedNo(request.getTag(), request.getCommand(), HumanReadableText.FAILURE_NO_SUCH_MAILBOX));
                return ReactorUtils.logAsMono(() -> LOGGER.debug("Select failed as mailbox does not exist {}", mailboxName, e));
            })
            .onErrorResume(MailboxException.class, e -> {
                no(request, responder, HumanReadableText.FAILED);
                return ReactorUtils.logAsMono(() -> LOGGER.error("Select failed for mailbox {}", mailboxName, e));
            });
    }

    private Mono<Void> respond(ImapSession session, MailboxPath fullMailboxPath, AbstractMailboxSelectionRequest request, Responder responder) {
        ClientSpecifiedUidValidity lastKnownUidValidity = request.getLastKnownUidValidity();
        IdRange[] knownSequences = request.getKnownSequenceSet();
        UidRange[] knownUids = request.getKnownUidSet();

        if (!lastKnownUidValidity.isUnknown() && !EnableProcessor.getEnabledCapabilities(session).contains(ImapConstants.SUPPORTS_QRESYNC)) {
            taggedBad(request, responder, HumanReadableText.QRESYNC_NOT_ENABLED);
            return Mono.empty();
        }

        return selectMailbox(fullMailboxPath, session, responder)
            .doOnNext(metaData -> {
                    SelectedMailbox selected = session.getSelected();

                    mailboxId(responder, selected.getMailboxId());
                    flags(responder, selected);
                    exists(responder, metaData, selected);
                    recent(responder, selected);
                    uidValidity(responder, metaData);
                })
            .flatMap(metadata -> firstUnseen(session, fullMailboxPath, responder, metadata.getFirstUnseen(), session.getSelected())
            .thenReturn(metadata))
            .doOnNext(metaData -> {
                SelectedMailbox selected = session.getSelected();
                permanentFlags(responder, metaData.getPermanentFlags(), selected);
                highestModSeq(responder, metaData);
                uidNext(responder, metaData);

                if (request.getCondstore()) {
                    condstoreEnablingCommand(session, responder, metaData, false);
                }

                if (!lastKnownUidValidity.isUnknown()) {
                    if (lastKnownUidValidity.correspondsTo(metaData.getUidValidity())) {


                        uidSet(request, metaData)
                            .ifPresent(Throwing.<UidRange[]>consumer(
                                uidSet -> respondVanished(session, responder, knownSequences, knownUids, selected, uidSet))
                                .sneakyThrow());

                        taggedOk(responder, request, metaData, HumanReadableText.SELECT);
                    } else {

                        taggedOk(responder, request, metaData, HumanReadableText.QRESYNC_UIDVALIDITY_MISMATCH);
                    }
                } else {
                    taggedOk(responder, request, metaData, HumanReadableText.SELECT);
                }

                SearchResUtil.resetSavedSequenceSet(session);
            })
            .then();
    }

    private Mono<MessageUid> firstUnseen(ImapSession session, MailboxPath fullMailboxPath, Responder responder, MessageUid firstUnseen, SelectedMailbox selected) {

        if (firstUnseen == null) {
            return Mono.empty();
        }

        return Flux.<MessageUid>concat(
            Flux.just(firstUnseen),
            Flux.range(0, 5)
                .concatMap(i -> retrieveFirstUnseen(session, fullMailboxPath, responder)))
            .filter(unseenUid -> unseen(responder, firstUnseen, selected))
            .next()
            .switchIfEmpty(Mono.fromCallable(() -> {
                LOGGER.info("Unable to uid for unseen message {} in mailbox {}", firstUnseen, selected.getMailboxId().serialize());
                return firstUnseen;
            }));
    }

    private Mono<MessageUid> retrieveFirstUnseen(ImapSession session, MailboxPath fullMailboxPath, Responder responder) {
        return selectMailbox(fullMailboxPath, session, responder)
            .map(MailboxMetaData::getFirstUnseen);
    }

    private Optional<UidRange[]> uidSet(AbstractMailboxSelectionRequest request, MailboxMetaData metaData) {
        return Optional.ofNullable(request.getUidSet())
            .or(() -> {
                MessageUid uidNext = metaData.getUidNext();
                if (!uidNext.isFirst()) {
                    return Optional.of(new UidRange[] {new UidRange(MessageUid.MIN_VALUE, uidNext.previous())});
                }
                return Optional.empty();
            });
    }

    private void respondVanished(ImapSession session, Responder responder, IdRange[] knownSequences, UidRange[] knownUids, SelectedMailbox selected, UidRange[] uidSet) {
        if (knownSequences != null && knownUids != null) {

            uidSet = recomputeUidSet(knownSequences, knownUids, selected, uidSet);

        }

        List<MessageRange> ranges = new ArrayList<>();
        for (UidRange range : uidSet) {
            MessageRange messageSet = range.toMessageRange();
            if (messageSet != null) {
                MessageRange normalizedMessageSet = normalizeMessageRange(session.getSelected(), messageSet);
                ranges.add(normalizedMessageSet);
            }
        }

        respondVanished(selected, ranges, responder);
    }

    @VisibleForTesting
    UidRange[] recomputeUidSet(IdRange[] knownSequences, UidRange[] knownUids, SelectedMailbox selected, UidRange[] uidSet) {
        int size = Math.min(knownSequences.length, knownUids.length);
        MessageUid firstKnownUid = IntStream.range(0, size)
            .mapToObj(i -> Pair.of(knownSequences[i], knownUids[i]))
            .map(pair -> Pair.of(pair.getLeft().getLowVal(), pair.getRight().getLowVal()))
            .map(pair -> Tuple.of(pair.getLeft(), pair.getRight(),
                selected.uid(pair.getLeft().intValue())
                    .filter(selectedUid -> selectedUid.equals(pair.getRight()))
                    .isPresent()))
            .takeWhile(t3 -> t3._3)
            .map(t3 -> t3._2)
            .reduce((t3_1, t3_2) -> t3_2)
            .orElse(MessageUid.MIN_VALUE);

        return filter(uidSet, firstKnownUid);
    }

    private UidRange[] filter(UidRange[] uidSet, MessageUid lowerBound) {
        return Arrays.stream(uidSet)
            .flatMap(range -> filter(range, lowerBound))
            .toArray(UidRange[]::new);
    }

    private Stream<UidRange> filter(UidRange range, MessageUid lowerBound) {
        if (range.getLowVal().compareTo(lowerBound) < 0) {
            if (range.getHighVal().compareTo(lowerBound) > 0) {
                return Stream.of(new UidRange(lowerBound, range.getHighVal()));
            } else {
                return Stream.empty();
            }
        } else {
            return Stream.of(range);
        }
    }

    private void highestModSeq(Responder responder, MailboxMetaData metaData) {
        ModSeq highestModSeq = metaData.getHighestModSeq();
        StatusResponse untaggedOk = statusResponseFactory.untaggedOk(HumanReadableText.HIGHEST_MOD_SEQ, ResponseCode.highestModSeq(highestModSeq));
        responder.respond(untaggedOk);        
    }

    private void uidNext(Responder responder, MailboxMetaData metaData) {
        final MessageUid uid = metaData.getUidNext();
        final StatusResponse untaggedOk = statusResponseFactory.untaggedOk(HumanReadableText.UIDNEXT, ResponseCode.uidNext(uid));
        responder.respond(untaggedOk);
    }

    private void taggedOk(Responder responder, ImapRequest request, MailboxMetaData metaData, HumanReadableText text) {
        final boolean writeable = metaData.isWriteable() && !openReadOnly;
        final ResponseCode code;
        if (writeable) {
            code = ResponseCode.readWrite();
        } else {
            code = ResponseCode.readOnly();
        }
        final StatusResponse taggedOk = statusResponseFactory.taggedOk(request.getTag(), request.getCommand(), text, code);
        responder.respond(taggedOk);
    }

    private boolean unseen(Responder responder, MessageUid firstUnseen, SelectedMailbox selected) {
        if (firstUnseen != null) {
            final MessageUid unseenUid = firstUnseen;

            return selected.msn(unseenUid).foldSilent(() -> {
                LOGGER.debug("No message found with uid {} in mailbox {}", unseenUid, selected.getMailboxId().serialize());
                return false;
            }, msn -> {
                final StatusResponse untaggedOk = statusResponseFactory.untaggedOk(HumanReadableText.unseen(msn), ResponseCode.unseen(msn));
                responder.respond(untaggedOk);
                return true;
            });
        }
        return true;
    }

    private void uidValidity(Responder responder, MailboxMetaData metaData) {
        final UidValidity uidValidity = metaData.getUidValidity();
        final StatusResponse untaggedOk = statusResponseFactory.untaggedOk(HumanReadableText.UID_VALIDITY, ResponseCode.uidValidity(uidValidity));
        responder.respond(untaggedOk);
    }

    private void recent(Responder responder, SelectedMailbox selected) {
        final int recentCount = selected.recentCount();
        final RecentResponse recentResponse = new RecentResponse(recentCount);
        responder.respond(recentResponse);
    }

    private void exists(Responder responder, MailboxMetaData metaData, SelectedMailbox selectedMailbox) {
        long messageCount = metaData.getMessageCount();
        selectedMailbox.applyAddedUids();
        long realMessageCount = selectedMailbox.existsCount();

        responder.respond(new ExistsResponse(realMessageCount));

        if (messageCount != realMessageCount) {
            LOGGER.warn("Invalid counter for {}, was {} and should have been {}", selectedMailbox.getMessageManager().getId().serialize(),
                messageCount, realMessageCount);
            mailboxCounterCorrector.fixCountersFor(selectedMailbox.getMessageManager())
                .subscribeOn(Schedulers.parallel())
                .subscribe();
        }
    }

    private void mailboxId(Responder responder, MailboxId mailboxId) {
        StatusResponse untaggedOk = statusResponseFactory.untaggedOk(HumanReadableText.OK, ResponseCode.mailboxId(mailboxId));
        responder.respond(untaggedOk);
    }

    private Mono<MailboxMetaData> selectMailbox(MailboxPath mailboxPath, ImapSession session, Responder responder) {
        final MailboxManager mailboxManager = getMailboxManager();
        final MailboxSession mailboxSession = session.getMailboxSession();
        final SelectedMailbox currentMailbox = session.getSelected();

        return Mono.from(mailboxManager.getMailboxReactive(mailboxPath, mailboxSession))
            .<MessageManager>handle(Throwing.biConsumer((mailbox, sink) -> {
                if (mailboxManager.hasRight(mailbox.getMailboxEntity(), MailboxACL.Right.Read, mailboxSession)) {
                    sink.next(mailbox);
                } else {
                    sink.error(new InsufficientRightsException("'r' right is needed to select a mailbox"));
                }
            }))
            .flatMap(Throwing.function(mailbox -> selectMailbox(session, responder, mailbox, currentMailbox)
                .doOnNext(sessionMailbox -> sessionMailbox.setReadOnly(openReadOnly))
                .flatMap(Throwing.function(sessionMailbox ->
                    mailbox.getMetaDataReactive(recentMode(!openReadOnly, mailbox, mailboxSession), mailboxSession, EnumSet.of(MailboxMetaData.Item.FirstUnseen, MailboxMetaData.Item.HighestModSeq, MailboxMetaData.Item.NextUid, MailboxMetaData.Item.MailboxCounters))
                        .doOnNext(next -> addRecent(next, sessionMailbox))))));
    }

    private MailboxMetaData.RecentMode recentMode(boolean reset, MessageManager mailbox, MailboxSession session) {
        if (reset) {
            try {
                if (getMailboxManager().myRights(mailbox.getMailboxEntity(), session).contains(MailboxACL.Right.Write)) {
                    return RESET;
                }
                return RETRIEVE;
            } catch (MailboxException e) {
                return RESET;
            }
        }
        return RETRIEVE;
    }

    private Mono<SelectedMailbox> selectMailbox(ImapSession session, Responder responder, MessageManager mailbox, SelectedMailbox currentMailbox) throws MailboxException {
        if (currentMailbox == null || !currentMailbox.getMailboxId().equals(mailbox.getId())) {
            if (currentMailbox != null && EnableProcessor.getEnabledCapabilities(session).contains(ImapConstants.SUPPORTS_QRESYNC)) {
                responder.respond(getStatusResponseFactory()
                    .untaggedOk(HumanReadableText.QRESYNC_CLOSED, ResponseCode.closed()));
            }
            SelectedMailboxImpl selectedMailbox = new SelectedMailboxImpl(getMailboxManager(), eventBus, session.getMailboxSession(), mailbox);

            return session.selected(selectedMailbox)
                .then(selectedMailbox.finishInit())
                .thenReturn(selectedMailbox);
        } else {
            return Mono.just(currentMailbox);
        }
    }

    private void addRecent(MailboxMetaData metaData, SelectedMailbox sessionMailbox) {
        final List<MessageUid> recentUids = metaData.getRecent();
        for (MessageUid uid : recentUids) {
            sessionMailbox.addRecent(uid);
        }
    }

    @Override
    public List<Capability> getImplementedCapabilities(ImapSession session) {
        return CAPS;
    }

    @Override
    public List<Capability> getPermitEnableCapabilities(ImapSession session) {
        return CAPS;
    }

    @Override
    public Mono<Void> enable(ImapMessage message, Responder responder, ImapSession session, Capability capability) {
        if (EnableProcessor.getEnabledCapabilities(session).contains(capability) == false) {
            SelectedMailbox sm = session.getSelected();
            if (capability.equals(ImapConstants.SUPPORTS_CONDSTORE) || capability.equals(ImapConstants.SUPPORTS_QRESYNC)) {
                if (sm != null) {
                    boolean send = true;
                    return getSelectedMailboxReactive(session,
                            Mono.error(() -> new EnableException("Unable to enable " + capability.asString(), new MailboxException("Session not in SELECTED state"))))
                        .flatMap(Throwing.function(mailbox -> mailbox.getMetaDataReactive(IGNORE, session.getMailboxSession(), EnumSet.of(MailboxMetaData.Item.HighestModSeq))))
                        .doOnNext(metaData -> condstoreEnablingCommand(session, responder, metaData, send))
                        .then();
                }
                boolean send = false;
                MailboxMetaData metaData  = null;
                return Mono.fromRunnable(() -> condstoreEnablingCommand(session, responder, metaData, send));
            }
        }
        return Mono.empty();
    }
    
    
}
