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

package org.apache.james.imap.api.process;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.mail.Flags;

import org.apache.james.events.EventListener;
import org.apache.james.mailbox.MessageManager;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.NullableMessageSequenceNumber;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MailboxPath;

import reactor.core.publisher.Mono;

public interface SelectedMailbox {

    int NO_SUCH_MESSAGE = -1;

    Mono<Void> deselect();

    void registerIdle(EventListener.ReactiveEventListener idle);

    void unregisterIdle();

    default void unregisterIdle(EventListener.ReactiveEventListener listener) {
        unregisterIdle();
    }

    boolean isIdling();

    NullableMessageSequenceNumber msn(MessageUid uid);

    Optional<MessageUid> uid(int index);

    boolean addRecent(MessageUid uid);

    boolean removeRecent(MessageUid uid);

    Collection<MessageUid> getRecent();

    int recentCount();

    long existsCount();

    Mono<MailboxPath> getPathReactive();

    MailboxId getMailboxId();

    MessageManager getMessageManager();

    boolean isRecent(MessageUid uid);

    boolean isDeletedByOtherSession();

    boolean applyAddedUids();

    Mono<Void> claimRecent();

    boolean isRecentUidRemoved();

    void resetRecentUidRemoved();


    void resetEvents();

    Collection<MessageUid> expungedUids();

    void resetExpungedUids(Collection<MessageUid> sentUids);
    
    NullableMessageSequenceNumber remove(MessageUid uid);

    Collection<MessageUid> takeFlagUpdateUids();

    Optional<MessageUid> getFirstUid();

    Optional<MessageUid> getLastUid();

    List<MessageUid> allUids();
    
    boolean isReadOnly();

    void setReadOnly(boolean readOnly);

    Flags getApplicableFlags();

    Flags getAnnouncedFlags();

    Flags announceApplicableFlags();

    Optional<Flags> announceApplicableFlags(Flags messageFlags);

}