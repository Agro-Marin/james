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

    /**
     * Unregisters the given IDLE listener only if it matches the currently registered listener.
     * Implementations should override this method to provide identity-safe unregistration
     * (e.g. via atomic compareAndSet) preventing delayed cleanups from unregistering newer listeners.
     * The default implementation falls back to {@link #unregisterIdle()} for backward compatibility.
     *
     * @param listener the listener instance to unregister
     */
    default void unregisterIdle(EventListener.ReactiveEventListener listener) {
        unregisterIdle();
    }

    boolean isIdling();

    /**
     * Return the msg index of the given uid or {@link NullableMessageSequenceNumber#noMessage()} instance if no
     * message with the given uid was found
     */
    NullableMessageSequenceNumber msn(MessageUid uid);

    Optional<MessageUid> uid(int index);

    /**
     * Add a recent uid
     * 
     * @return true if it was successfully
     */
    boolean addRecent(MessageUid uid);

    /**
     * Remove a recent uid
     * 
     * @return true if it was successfully
     */
    boolean removeRecent(MessageUid uid);

    Collection<MessageUid> getRecent();

    int recentCount();

    long existsCount();

    Mono<MailboxPath> getPathReactive();

    MailboxId getMailboxId();

    MessageManager getMessageManager();

    /**
     * Is the given uid recent ?
     * 
     * @return true if the given uid is recent
     */
    boolean isRecent(MessageUid uid);

    /**
     * Is the mailbox deleted?
     * 
     * @return true when the mailbox has been deleted by another session, false
     *         otherwise
     */
    boolean isDeletedByOtherSession();

    /**
     * Give the uids added since the last call sequence numbers, after every known message. Until then no
     * response names them, so the caller must send the EXISTS response announcing them.
     *
     * @return true if uids were added
     */
    boolean applyAddedUids();

    Mono<Void> claimRecent();

    /**
     * Was the recent uid removed ?
     * 
     * @return true if the recent uid for this mailbox was removed
     */
    boolean isRecentUidRemoved();

    void resetRecentUidRemoved();


    void resetEvents();

    Collection<MessageUid> expungedUids();

    void resetExpungedUids(Collection<MessageUid> sentUids);
    
    /**
     * Removes the given UID.
     * 
     * @param uid
     *            not null
     * @return the message sequence number that the UID held before or
     *         {@link NullableMessageSequenceNumber#noMessage()} instance if no message with the given uid was
     *         found being expunged
     */
    NullableMessageSequenceNumber remove(MessageUid uid);

    Collection<MessageUid> takeFlagUpdateUids();

    Optional<MessageUid> getFirstUid();

    Optional<MessageUid> getLastUid();

    List<MessageUid> allUids();
    
    /**
     * Was this mailbox selected read-only, that is to say by EXAMINE rather than by SELECT ?
     *
     * https://datatracker.ietf.org/doc/html/rfc3501#section-6.3.2
     *      [EXAMINE] is identical to SELECT and returns the same output; however, the selected
     *      mailbox is identified as read-only. No changes to the permanent state of the mailbox,
     *      including per-user state, are permitted.
     *
     * @return true when the mailbox was selected by EXAMINE
     */
    boolean isReadOnly();

    void setReadOnly(boolean readOnly);

    Flags getApplicableFlags();

    Flags getAnnouncedFlags();

    Flags announceApplicableFlags();

    Optional<Flags> announceApplicableFlags(Flags messageFlags);

}