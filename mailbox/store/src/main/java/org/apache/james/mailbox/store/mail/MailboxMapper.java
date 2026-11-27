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

import java.util.List;

import org.apache.james.core.Username;
import org.apache.james.mailbox.acl.ACLDiff;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MailboxACL;
import org.apache.james.mailbox.model.MailboxACL.Right;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MailboxPath;
import org.apache.james.mailbox.model.UidValidity;
import org.apache.james.mailbox.model.search.MailboxQuery;
import org.apache.james.mailbox.model.search.Wildcard;
import org.apache.james.mailbox.store.transaction.Mapper;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MailboxMapper extends Mapper {

    Mono<Mailbox> create(MailboxPath mailboxPath, UidValidity uidValidity);

    default Mono<MailboxId> rename(Mailbox mailbox, MailboxPath previousPath) {
        return rename(mailbox);
    }

    Mono<MailboxId> rename(Mailbox mailbox);

    Mono<Void> delete(Mailbox mailbox);

  
    Mono<Mailbox> findMailboxByPath(MailboxPath mailboxName);

    default Mono<Boolean> pathExists(MailboxPath mailboxName) {
        return findMailboxByPath(mailboxName).hasElement();
    }

    Mono<Mailbox> findMailboxById(MailboxId mailboxId);

    Flux<Mailbox> findNonPersonalMailboxes(Username userName, Right right);

    Flux<Mailbox> findMailboxWithPathLike(MailboxQuery.UserBound query);

    default Flux<MailboxId> userMailboxes(Username username) {
        return findMailboxWithPathLike(
            MailboxQuery.builder()
                .privateNamespace()
                .username(username)
                .expression(Wildcard.INSTANCE)
                .build()
                .asUserBound())
            .map(Mailbox::getMailboxId);
    }

    Mono<Boolean> hasChildren(Mailbox mailbox, char delimiter);

    Mono<ACLDiff> updateACL(Mailbox mailbox, MailboxACL.ACLCommand mailboxACLCommand);

    Mono<ACLDiff> setACL(Mailbox mailbox, MailboxACL mailboxACL);

    Flux<Mailbox> list();
}
