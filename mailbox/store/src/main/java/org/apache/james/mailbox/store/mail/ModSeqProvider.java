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
package org.apache.james.mailbox.store.mail;

import org.apache.james.mailbox.ModSeq;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MailboxId;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

public interface ModSeqProvider {

    ModSeq nextModSeq(Mailbox mailbox) throws MailboxException;

    ModSeq nextModSeq(MailboxId mailboxId) throws MailboxException;

    ModSeq highestModSeq(Mailbox mailbox) throws MailboxException;

    default Mono<ModSeq> highestModSeqReactive(Mailbox mailbox) {
        return Mono.fromCallable(() -> highestModSeq(mailbox))
            .subscribeOn(Schedulers.boundedElastic());
    }

    ModSeq highestModSeq(MailboxId mailboxId) throws MailboxException;

    default Mono<ModSeq> nextModSeqReactive(MailboxId mailboxId) {
        return Mono.fromCallable(() -> nextModSeq(mailboxId))
            .subscribeOn(Schedulers.boundedElastic());
    }
}
