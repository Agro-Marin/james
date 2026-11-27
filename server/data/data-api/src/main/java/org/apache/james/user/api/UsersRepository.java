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

package org.apache.james.user.api;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import org.apache.james.core.Domain;
import org.apache.james.core.MailAddress;
import org.apache.james.core.Username;
import org.apache.james.user.api.model.User;
import org.apache.james.user.api.model.UsernamePredicate;
import org.apache.james.user.api.model.UsersPaginationHelpers;
import org.apache.james.util.ReactorUtils;
import org.reactivestreams.Publisher;

import com.github.fge.lambdas.Throwing;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsersRepository {

    String LOCALPART_DETAIL_DELIMITER = "+";

    void addUser(Username username, String password) throws UsersRepositoryException;

    User getUserByName(Username name) throws UsersRepositoryException;

    void updateUser(User user) throws UsersRepositoryException;

    void removeUser(Username name) throws UsersRepositoryException;

    boolean contains(Username name) throws UsersRepositoryException;

    Publisher<Boolean> containsReactive(Username name);

    Optional<Username> test(Username name, String password) throws UsersRepositoryException;

    int countUsers() throws UsersRepositoryException;

    Iterator<Username> list() throws UsersRepositoryException;

    Publisher<Username> listReactive();

    boolean supportVirtualHosting();

    default Username getUsername(MailAddress mailAddress) throws UsersRepositoryException {
        if (supportVirtualHosting()) {
            return Username.of(mailAddress.stripDetails(LOCALPART_DETAIL_DELIMITER).asString());
        } else {
            return Username.of(mailAddress.stripDetails(LOCALPART_DETAIL_DELIMITER).getLocalPart());
        }
    }

    MailAddress getMailAddressFor(Username username) throws UsersRepositoryException;
    
    boolean isAdministrator(Username username) throws UsersRepositoryException;

    boolean isReadOnly();

    default void assertValid(Username username) throws UsersRepositoryException {
        if (username.getDomainPart().isPresent() != supportVirtualHosting()) {
            throw new UsersRepositoryException(username.asString() + " username candidate do not match the virtualHosting strategy");
        }
    }

    default Mono<Void> assertValidReactive(Username username) {
        return Mono.fromRunnable(Throwing.runnable(() -> assertValid(username)).sneakyThrow())
            .subscribeOn(ReactorUtils.BLOCKING_CALL_WRAPPER)
            .then();
    }

    default Publisher<Username> searchPaginated(List<UsernamePredicate> predicates, Optional<Username> anchor, Optional<Integer> limit) {
        Publisher<Username> candidates = UsersPaginationHelpers.domain(predicates)
            .<Publisher<Username>>map(this::listUsersOfADomainReactive)
            .orElseGet(this::listReactive);
        return UsersPaginationHelpers.paginate(candidates, predicates, anchor, limit);
    }

    default Publisher<Username> listUsersOfADomainReactive(Domain domain) {
        return Flux.from(listReactive())
            .filter(username -> username.getDomainPart()
                .map(domain::equals)
                .orElse(!supportVirtualHosting()));
    }
}
