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

package org.apache.james.mailbox;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import jakarta.mail.Flags;
import jakarta.mail.internet.SharedInputStream;

import org.apache.commons.io.IOUtils;
import org.apache.james.mailbox.MessageManager.MailboxMetaData.RecentMode;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.exception.UnsupportedCriteriaException;
import org.apache.james.mailbox.exception.UnsupportedRightException;
import org.apache.james.mailbox.model.ByteContent;
import org.apache.james.mailbox.model.ComposedMessageId;
import org.apache.james.mailbox.model.ComposedMessageIdWithMetaData;
import org.apache.james.mailbox.model.Content;
import org.apache.james.mailbox.model.FetchGroup;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MailboxACL;
import org.apache.james.mailbox.model.MailboxCounters;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MailboxPath;
import org.apache.james.mailbox.model.MessageAttachmentMetadata;
import org.apache.james.mailbox.model.MessageRange;
import org.apache.james.mailbox.model.MessageResult;
import org.apache.james.mailbox.model.MessageResultIterator;
import org.apache.james.mailbox.model.SearchQuery;
import org.apache.james.mailbox.model.ThreadId;
import org.apache.james.mailbox.model.UidValidity;
import org.apache.james.mime4j.dom.Message;
import org.apache.james.mime4j.message.DefaultMessageWriter;
import org.reactivestreams.Publisher;

import com.github.fge.lambdas.Throwing;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MessageManager {

    enum FlagsUpdateMode {
        ADD,
        REMOVE,
        REPLACE
    }

    long getMessageCount(MailboxSession mailboxSession) throws MailboxException;

    MailboxCounters getMailboxCounters(MailboxSession mailboxSession) throws MailboxException;

    Publisher<MailboxCounters> getMailboxCountersReactive(MailboxSession mailboxSession);

    /**
     * Return if the Mailbox is writable
     * @deprecated use
     *             {@link #getMetaData(RecentMode, MailboxSession, MailboxMetaData.FetchGroup)}
     */
    @Deprecated
    boolean isWriteable(MailboxSession session) throws MailboxException;

    Publisher<MessageUid> search(SearchQuery searchQuery, MailboxSession mailboxSession) throws MailboxException;

    Iterator<MessageUid> expunge(MessageRange set, MailboxSession mailboxSession) throws MailboxException;

    default Flux<MessageUid> expungeReactive(MessageRange set, MailboxSession mailboxSession) {
        return Flux.fromStream(Throwing.supplier(() -> StreamSupport.stream(
            Spliterators.spliteratorUnknownSize(expunge(set, mailboxSession), Spliterator.ORDERED),
            false)));
    }

    void delete(List<MessageUid> uids, MailboxSession mailboxSession) throws MailboxException;

    default Mono<Void> deleteReactive(List<MessageUid> uids, MailboxSession mailboxSession) {
        return Mono.fromRunnable(Throwing.runnable(() -> delete(uids, mailboxSession)));
    }

    Map<MessageUid, Flags> setFlags(Flags flags, FlagsUpdateMode flagsUpdateMode, MessageRange set, MailboxSession mailboxSession) throws MailboxException;

    default Publisher<Map<MessageUid, Flags>> setFlagsReactive(Flags flags, FlagsUpdateMode flagsUpdateMode, MessageRange set, MailboxSession mailboxSession) {
        return Mono.fromCallable(() -> setFlags(flags, flagsUpdateMode, set, mailboxSession));
    }

    default Publisher<Map<MessageUid, Flags>> setFlagsReactive(Flags flags, FlagsUpdateMode flagsUpdateMode, List<MessageRange> sets, MailboxSession mailboxSession) {
        return Flux.fromIterable(sets)
            .concatMap(set -> Mono.from(setFlagsReactive(flags, flagsUpdateMode, set, mailboxSession)))
            .flatMapIterable(Map::entrySet)
            .collectMap(Map.Entry::getKey, Map.Entry::getValue);
    }

    class AppendResult {
        private final ComposedMessageId id;
        private final Long size;
        private final Optional<List<MessageAttachmentMetadata>> messageAttachments;
        private final ThreadId threadId;

        public AppendResult(ComposedMessageId id, Long size, Optional<List<MessageAttachmentMetadata>> messageAttachments, ThreadId threadId) {
            this.id = id;
            this.size = size;
            this.messageAttachments = messageAttachments;
            this.threadId = threadId;
        }

        public ComposedMessageId getId() {
            return id;
        }

        public Long getSize() {
            return size;
        }

        public List<MessageAttachmentMetadata> getMessageAttachments() {
            Preconditions.checkState(messageAttachments.isPresent(), "'attachment storage' not supported by the implementation");
            return messageAttachments.get();
        }

        public ThreadId getThreadId() {
            return threadId;
        }

        @Override
        public final boolean equals(Object o) {
            if (o instanceof AppendResult) {
                AppendResult that = (AppendResult) o;

                return Objects.equals(this.id, that.id)
                    && Objects.equals(this.messageAttachments, that.messageAttachments)
                    && Objects.equals(this.size, that.size)
                    && Objects.equals(this.threadId, that.threadId);
            }
            return false;
        }

        @Override
        public final int hashCode() {
            return Objects.hash(id, messageAttachments, size, threadId);
        }
    }

    AppendResult appendMessage(InputStream msgIn, Date internalDate, MailboxSession mailboxSession, boolean isRecent, Flags flags) throws MailboxException;

    class AppendCommand {

        public static AppendCommand from(Message.Builder builder) throws IOException {
            return builder().build(builder);
        }

        public static AppendCommand from(Message message) throws IOException {
            return builder().build(message);
        }

        public static AppendCommand from(Content message) {
            return builder().build(message);
        }

        public static AppendCommand from(SharedInputStream message) {
            return builder().build(message);
        }

        public static class Builder {
            private Optional<Date> internalDate;
            private Optional<Boolean> isRecent;
            private Optional<Boolean> isDelivery;
            private Optional<Flags> flags;
            private Optional<Message> maybeParsedMessage;

            private Builder() {
                this.internalDate = Optional.empty();
                this.isRecent = Optional.empty();
                this.isDelivery = Optional.empty();
                this.flags = Optional.empty();
                this.maybeParsedMessage = Optional.empty();
            }

            public Builder withFlags(Flags flags) {
                this.flags = Optional.of(flags);
                return this;
            }

            public Builder withInternalDate(Date date) {
                this.internalDate = Optional.of(date);
                return this;
            }

            public Builder withInternalDate(Optional<Date> date) {
                this.internalDate = date;
                return this;
            }

            public Builder isRecent(boolean recent) {
                this.isRecent = Optional.of(recent);
                return this;
            }

            public Builder recent() {
                return isRecent(true);
            }

            public Builder notRecent() {
                return isRecent(false);
            }

            public Builder isDelivery(boolean isDelivery) {
                this.isDelivery = Optional.of(isDelivery);
                return this;
            }

            public Builder delivery() {
                return isDelivery(true);
            }

            public Builder notDelivery() {
                return isDelivery(false);
            }

            public Builder withParsedMessage(Message message) {
                this.maybeParsedMessage = Optional.of(message);
                return this;
            }

            public AppendCommand build(Content msgIn) {
                return new AppendCommand(
                    msgIn,
                    internalDate.orElse(new Date()),
                    isRecent.orElse(true),
                    isDelivery.orElse(false),
                    flags.orElse(new Flags()),
                    maybeParsedMessage);
            }

            public AppendCommand build(SharedInputStream msgIn) {
                return build(new Content() {
                    @Override
                    public InputStream getInputStream() {
                        return msgIn.newStream(0, -1);
                    }

                    @Override
                    public long size() throws MailboxException {
                        try {
                            return IOUtils.consume(getInputStream());
                        } catch (IOException e) {
                            throw new MailboxException("Cannot compute content size", e);
                        }
                    }
                });
            }

            public AppendCommand build(byte[] msgIn) {
                return build(new ByteContent(msgIn));
            }

            public AppendCommand build(String msgIn) {
                return build(msgIn.getBytes(StandardCharsets.UTF_8));
            }

            public AppendCommand build(Message message) throws IOException {
                return withParsedMessage(message)
                    .build(DefaultMessageWriter.asBytes(message));
            }

            public AppendCommand build(Message.Builder messageBuilder) throws IOException {
                return build(messageBuilder.build());
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        private final Content msgIn;
        private final Date internalDate;
        private final boolean isRecent;
        private final boolean isDelivery;
        private final Flags flags;
        private final Optional<Message> maybeParsedMessage;

        private AppendCommand(Content msgIn, Date internalDate, boolean isRecent, boolean isDelivery, Flags flags, Optional<Message> maybeParsedMessage) {
            this.msgIn = msgIn;
            this.internalDate = internalDate;
            this.isRecent = isRecent;
            this.isDelivery = isDelivery;
            this.flags = flags;
            this.maybeParsedMessage = maybeParsedMessage;
        }

        public Content getMsgIn() {
            return msgIn;
        }

        public Date getInternalDate() {
            return internalDate;
        }

        public boolean isRecent() {
            return isRecent;
        }

        public boolean isDelivery() {
            return isDelivery;
        }

        public Flags getFlags() {
            return flags;
        }

        public Optional<Message> getMaybeParsedMessage() {
            return maybeParsedMessage;
        }
    }

    AppendResult appendMessage(AppendCommand appendCommand, MailboxSession session) throws MailboxException;

    Publisher<AppendResult> appendMessageReactive(AppendCommand appendCommand, MailboxSession session);

    MessageResultIterator getMessages(MessageRange set, FetchGroup fetchGroup, MailboxSession mailboxSession) throws MailboxException;

    default Publisher<MessageResult> getMessagesReactive(MessageRange set, FetchGroup fetchGroup, MailboxSession mailboxSession) {
        try {
            MessageResultIterator messages = getMessages(set, fetchGroup, mailboxSession);
            Stream<MessageResult> stream = StreamSupport.stream(
                Spliterators.spliteratorUnknownSize(messages, Spliterator.ORDERED),
                false);
            return Flux.fromStream(stream);
        } catch (MailboxException e) {
            return Flux.error(e);
        }
    }

    Publisher<ComposedMessageIdWithMetaData> listMessagesMetadata(MessageRange set, MailboxSession session);

    Mailbox getMailboxEntity() throws MailboxException;


    MailboxId getId();
    
    MailboxPath getMailboxPath();

    Flags getApplicableFlags(MailboxSession session) throws MailboxException;

    default Mono<Flags> getApplicableFlagsReactive(MailboxSession session) {
        return Mono.fromCallable(() -> getApplicableFlags(session));
    }

    default MailboxMetaData getMetaData(RecentMode recentMode, MailboxSession mailboxSession, MailboxMetaData.FetchGroup fetchGroup) throws MailboxException {
        return getMetaData(recentMode, mailboxSession, fetchGroup.getItems());
    }

    MailboxMetaData getMetaData(RecentMode recentMode, MailboxSession mailboxSession, EnumSet<MailboxMetaData.Item> items) throws MailboxException;

    default Mono<MailboxMetaData> getMetaDataReactive(RecentMode recentMode, MailboxSession mailboxSession, EnumSet<MailboxMetaData.Item> items) throws MailboxException {
        return Mono.fromCallable(() -> getMetaData(recentMode, mailboxSession, items));
    }

    class MailboxMetaData {

        public enum RecentMode {
            RESET,
            RETRIEVE,
            IGNORE
        }

        public enum Item {
            MailboxCounters,
            FirstUnseen,
            HighestModSeq,
            NextUid
        }

        public enum FetchGroup {

            NO_UNSEEN(EnumSet.of(Item.MailboxCounters, Item.NextUid, Item.HighestModSeq)),

            UNSEEN_COUNT(EnumSet.of(Item.MailboxCounters, Item.NextUid, Item.HighestModSeq)),

            FIRST_UNSEEN(EnumSet.of(Item.MailboxCounters, Item.NextUid, Item.HighestModSeq, Item.FirstUnseen)),

            NO_COUNT(EnumSet.of(Item.NextUid, Item.HighestModSeq));

            private final EnumSet<Item> items;

            FetchGroup(EnumSet<Item> items) {
                this.items = items;
            }

            public EnumSet<Item> getItems() {
                return items;
            }
        }

        public static MailboxMetaData sensibleInformationFree(MailboxACL resolvedAcl, UidValidity uidValidity, boolean writeable) {
            ImmutableList<MessageUid> recents = ImmutableList.of();
            MessageUid uidNext = MessageUid.MIN_VALUE;
            ModSeq highestModSeq = ModSeq.first();
            long messageCount = 0L;
            long unseenCount = 0L;
            MessageUid firstUnseen = null;
            return new MailboxMetaData(
                recents,
                new Flags(),
                uidValidity,
                uidNext,
                highestModSeq,
                messageCount,
                unseenCount,
                firstUnseen,
                writeable,
                resolvedAcl);
        }

        private final long recentCount;
        private final ImmutableList<MessageUid> recent;
        private final Flags permanentFlags;
        private final UidValidity uidValidity;
        private final MessageUid nextUid;
        private final long messageCount;
        private final long unseenCount;
        private final MessageUid firstUnseen;
        private final boolean writeable;
        private final ModSeq highestModSeq;
        private final MailboxACL acl;

        public MailboxMetaData(List<MessageUid> recent, Flags permanentFlags, UidValidity uidValidity, MessageUid uidNext, ModSeq highestModSeq, long messageCount, long unseenCount, MessageUid firstUnseen, boolean writeable, MailboxACL acl) {
            this.recent = Optional.ofNullable(recent).map(ImmutableList::copyOf).orElseGet(ImmutableList::of);
            this.highestModSeq = highestModSeq;
            this.recentCount = this.recent.size();

            this.permanentFlags = permanentFlags;
            this.uidValidity = uidValidity;
            this.nextUid = uidNext;
            this.messageCount = messageCount;
            this.unseenCount = unseenCount;
            this.firstUnseen = firstUnseen;
            this.writeable = writeable;
            this.acl = acl;
        }

        public long countRecent() {
            return recentCount;
        }

        public Flags getPermanentFlags() {
            return permanentFlags;
        }


        public List<MessageUid> getRecent() {
            return recent;
        }

        public UidValidity getUidValidity() {
            return uidValidity;
        }

        public MessageUid getUidNext() {
            return nextUid;
        }

        public long getMessageCount() {
            return messageCount;
        }

        public long getUnseenCount() {
            return unseenCount;
        }

        public MessageUid getFirstUnseen() {
            return firstUnseen;
        }

        public boolean isWriteable() {
            return writeable;
        }

        public ModSeq getHighestModSeq() {
            return highestModSeq;
        }


        public MailboxACL getACL() {
            return acl;
        }

    }

    Flags getPermanentFlags(MailboxSession session);

    MailboxACL getResolvedAcl(MailboxSession mailboxSession) throws UnsupportedRightException;
}
