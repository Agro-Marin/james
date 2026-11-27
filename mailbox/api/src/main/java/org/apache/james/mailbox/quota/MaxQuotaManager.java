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

package org.apache.james.mailbox.quota;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.apache.james.core.Domain;
import org.apache.james.core.quota.QuotaCountLimit;
import org.apache.james.core.quota.QuotaSizeLimit;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.model.Quota;
import org.apache.james.mailbox.model.Quota.Scope;
import org.apache.james.mailbox.model.QuotaRoot;
import org.apache.james.util.ReactorUtils;
import org.reactivestreams.Publisher;

import reactor.core.publisher.Mono;

public interface MaxQuotaManager {

    void setMaxStorage(QuotaRoot quotaRoot, QuotaSizeLimit maxStorageQuota) throws MailboxException;

    Publisher<Void> setMaxStorageReactive(QuotaRoot quotaRoot, QuotaSizeLimit maxStorageQuota);

    void setMaxMessage(QuotaRoot quotaRoot, QuotaCountLimit maxMessageCount) throws MailboxException;

    Publisher<Void> setMaxMessageReactive(QuotaRoot quotaRoot, QuotaCountLimit maxMessageCount);

    void removeMaxMessage(QuotaRoot quotaRoot) throws MailboxException;

    Publisher<Void> removeMaxMessageReactive(QuotaRoot quotaRoot);

    void removeMaxStorage(QuotaRoot quotaRoot) throws MailboxException;

    Publisher<Void> removeMaxStorageReactive(QuotaRoot quotaRoot);

    void setGlobalMaxStorage(QuotaSizeLimit globalMaxStorage) throws MailboxException;

    Publisher<Void> setGlobalMaxStorageReactive(QuotaSizeLimit globalMaxStorage);

    void removeGlobalMaxStorage() throws MailboxException;

    Publisher<Void> removeGlobalMaxStorageReactive();

    void setGlobalMaxMessage(QuotaCountLimit globalMaxMessageCount) throws MailboxException;

    Publisher<Void> setGlobalMaxMessageReactive(QuotaCountLimit globalMaxMessageCount);

    void removeGlobalMaxMessage() throws MailboxException;

    Publisher<Void> removeGlobalMaxMessageReactive();

    Optional<QuotaSizeLimit> getGlobalMaxStorage() throws MailboxException;

    Publisher<QuotaSizeLimit> getGlobalMaxStorageReactive();

    Optional<QuotaCountLimit> getGlobalMaxMessage() throws MailboxException;

    Publisher<QuotaCountLimit> getGlobalMaxMessageReactive();

    default Optional<QuotaSizeLimit> getMaxStorage(QuotaRoot quotaRoot) throws MailboxException {
        Map<Scope, QuotaSizeLimit> maxStorageDetails = listMaxStorageDetails(quotaRoot);
        return getMaxStorage(maxStorageDetails);
    }

    default Optional<QuotaSizeLimit> getMaxStorage(Map<Quota.Scope, QuotaSizeLimit> maxStorageDetails) {
        return Quota.allScopes()
            .map(maxStorageDetails::get)
            .filter(Objects::nonNull)
            .findFirst();
    }

    default Optional<QuotaCountLimit> getMaxMessage(QuotaRoot quotaRoot) throws MailboxException {
        Map<Scope, QuotaCountLimit> maxMessagesDetails = listMaxMessagesDetails(quotaRoot);
        return getMaxMessage(maxMessagesDetails);
    }

    default Optional<QuotaCountLimit> getMaxMessage(Map<Quota.Scope, QuotaCountLimit> maxMessagesDetails) {
        return Stream.of(Quota.Scope.User, Quota.Scope.Domain, Quota.Scope.Global)
            .map(maxMessagesDetails::get)
            .filter(Objects::nonNull)
            .findFirst();
    }

    Map<Quota.Scope, QuotaCountLimit> listMaxMessagesDetails(QuotaRoot quotaRoot);

    default Publisher<Map<Scope, QuotaCountLimit>> listMaxMessagesDetailsReactive(QuotaRoot quotaRoot) {
        return Mono.fromCallable(() -> listMaxMessagesDetails(quotaRoot))
            .subscribeOn(ReactorUtils.BLOCKING_CALL_WRAPPER);
    }

    Map<Quota.Scope, QuotaSizeLimit> listMaxStorageDetails(QuotaRoot quotaRoot);

    default Publisher<Map<Quota.Scope, QuotaSizeLimit>> listMaxStorageDetailsReactive(QuotaRoot quotaRoot) {
        return Mono.fromCallable(() -> listMaxStorageDetails(quotaRoot))
            .subscribeOn(ReactorUtils.BLOCKING_CALL_WRAPPER);
    }


    default QuotaDetails quotaDetails(QuotaRoot quotaRoot) {
        return new QuotaDetails(listMaxMessagesDetails(quotaRoot), listMaxStorageDetails(quotaRoot));
    }

    default Publisher<QuotaDetails> quotaDetailsReactive(QuotaRoot quotaRoot) {
        return Mono.zip(
            Mono.from(listMaxMessagesDetailsReactive(quotaRoot)),
            Mono.from(listMaxStorageDetailsReactive(quotaRoot)))
            .map(tuple -> new QuotaDetails(tuple.getT1(), tuple.getT2()));
    }

    Optional<QuotaCountLimit> getDomainMaxMessage(Domain domain);

    Publisher<QuotaCountLimit> getDomainMaxMessageReactive(Domain domain);

    void setDomainMaxMessage(Domain domain, QuotaCountLimit count) throws MailboxException;

    Publisher<Void> setDomainMaxMessageReactive(Domain domain, QuotaCountLimit count);

    void removeDomainMaxMessage(Domain domain) throws MailboxException;

    Publisher<Void> removeDomainMaxMessageReactive(Domain domain);

    void setDomainMaxStorage(Domain domain, QuotaSizeLimit size) throws MailboxException;

    Publisher<Void> setDomainMaxStorageReactive(Domain domain, QuotaSizeLimit size);

    Optional<QuotaSizeLimit> getDomainMaxStorage(Domain domain);

    Publisher<QuotaSizeLimit> getDomainMaxStorageReactive(Domain domain);

    void removeDomainMaxStorage(Domain domain) throws MailboxException;

    Publisher<Void> removeDomainMaxStorageReactive(Domain domain);

    class QuotaDetails {
        private final Map<Quota.Scope, QuotaCountLimit> maxMessageDetails;
        private final Map<Quota.Scope, QuotaSizeLimit> maxStorageDetails;

        public QuotaDetails(Map<Scope, QuotaCountLimit> maxMessageDetails, Map<Scope, QuotaSizeLimit> maxStorageDetails) {
            this.maxMessageDetails = maxMessageDetails;
            this.maxStorageDetails = maxStorageDetails;
        }

        public Map<Scope, QuotaCountLimit> getMaxMessageDetails() {
            return maxMessageDetails;
        }

        public Map<Scope, QuotaSizeLimit> getMaxStorageDetails() {
            return maxStorageDetails;
        }
    }
}