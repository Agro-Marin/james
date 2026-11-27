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

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import javax.net.ssl.SSLSession;

import org.apache.commons.text.RandomStringGenerator;
import org.apache.james.core.Username;
import org.apache.james.imap.api.ImapSessionState;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.protocols.api.CommandDetectionSession;
import org.apache.james.util.MDCBuilder;

import reactor.core.publisher.Mono;

public interface ImapSession extends CommandDetectionSession {
    String MDC_KEY = "bound_MDC";

    class SessionId {
        private static final RandomStringGenerator RANDOM_STRING_GENERATOR = new RandomStringGenerator.Builder()
            .withinRange('a', 'z')
            .build();
        private static final int LENGTH = 12;

        public static SessionId generate() {
            return new SessionId("SID-" + RANDOM_STRING_GENERATOR.generate(LENGTH));
        }

        private final String value;

        private SessionId(String value) {
            this.value = value;
        }

        public String asString() {
            return value;
        }

        @Override
        public final boolean equals(Object o) {
            if (o instanceof SessionId) {
                SessionId sessionId = (SessionId) o;

                return Objects.equals(this.value, sessionId.value);
            }
            return false;
        }

        @Override
        public final int hashCode() {
            return Objects.hash(value);
        }

        @Override
        public String toString() {
            return asString();
        }
    }

    String MAILBOX_SESSION_ATTRIBUTE_SESSION_KEY = "org.apache.james.api.imap.MAILBOX_SESSION_ATTRIBUTE_SESSION_KEY";

    SessionId sessionId();

    default void executeSafely(Runnable runnable) {
        runnable.run();
    }

    default ImapProcessor.Responder threadSafe(ImapProcessor.Responder responder) {
        return responder;
    }

    Mono<Void> logout();

    default void cancelOngoingProcessing() {

    }

    default boolean backpressureNeeded(Runnable restoreBackpressure) {
        return false;
    }

    default boolean isConnected() {
        return true;
    }

    ImapSessionState getState();

    void authenticated();

    Mono<Void> selected(SelectedMailbox mailbox);

    Mono<Void> deselect();

    SelectedMailbox getSelected();

    Object getAttribute(String key);

    void setAttribute(String key, Object value);

    boolean startTLS(Runnable runnable);

    boolean isTLSActive();
 
    boolean supportStartTLS();

    Optional<SSLSession> getSSLSession();
    
    boolean isCompressionActive();

    boolean isCompressionSupported();

    boolean startCompression(Runnable runnable);

    void pushLineHandler(ImapLineHandler lineHandler);

    void popLineHandler();

    default void withMDC(Runnable runnable) {
        try (Closeable c = mdc().build()) {
            runnable.run();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    default MDCBuilder mdc() {
        if (getAttribute(MDC_KEY) instanceof MDCBuilder mdcBuilder) {
            return mdcBuilder;
        }
        return MDCBuilder.create();
    }

    InetSocketAddress getRemoteAddress();

    default void setMailboxSession(MailboxSession mailboxSession) {
        setAttribute(MAILBOX_SESSION_ATTRIBUTE_SESSION_KEY, mailboxSession);
    }

    default MailboxSession getMailboxSession() {
        return (MailboxSession) getAttribute(MAILBOX_SESSION_ATTRIBUTE_SESSION_KEY);
    }

    default Username getUserName() {
        return Optional.ofNullable(getMailboxSession())
            .map(MailboxSession::getUser)
            .orElse(null);
    }

    void schedule(Runnable runnable, Duration waitDelay);

}
