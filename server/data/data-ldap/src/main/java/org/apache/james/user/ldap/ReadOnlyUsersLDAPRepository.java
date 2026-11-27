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

package org.apache.james.user.ldap;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import org.apache.commons.configuration2.HierarchicalConfiguration;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.configuration2.tree.ImmutableNode;
import org.apache.james.core.Username;
import org.apache.james.domainlist.api.DomainList;
import org.apache.james.lifecycle.api.Configurable;
import org.apache.james.metrics.api.GaugeRegistry;
import org.apache.james.user.api.InvalidUsernameException;
import org.apache.james.user.api.UsersRepositoryException;
import org.apache.james.user.lib.UsersRepositoryImpl;

import com.github.fge.lambdas.Throwing;
import com.unboundid.ldap.sdk.LDAPConnectionPool;
import com.unboundid.ldap.sdk.LDAPException;

import reactor.core.publisher.Mono;

public class ReadOnlyUsersLDAPRepository extends UsersRepositoryImpl<ReadOnlyLDAPUsersDAO> implements Configurable {
    private final LdapRepositoryConfiguration ldapConfiguration;

    @Inject
    public ReadOnlyUsersLDAPRepository(DomainList domainList,
                                       GaugeRegistry gaugeRegistry,
                                       LDAPConnectionPool ldapConnectionPool,
                                       LdapRepositoryConfiguration configuration) {
        super(domainList, new ReadOnlyLDAPUsersDAO(gaugeRegistry, ldapConnectionPool, configuration));
        this.ldapConfiguration = configuration;
    }

    public ReadOnlyUsersLDAPRepository(DomainList domainList,
                                       GaugeRegistry gaugeRegistry,
                                       LdapRepositoryConfiguration configuration) throws LDAPException {
        super(domainList, new ReadOnlyLDAPUsersDAO(gaugeRegistry, new LDAPConnectionFactory(configuration).getLdapConnectionPool(), configuration));
        this.ldapConfiguration = configuration;
    }

    @Override
    public void configure(HierarchicalConfiguration<ImmutableNode> configuration) throws ConfigurationException {
        super.configure(configuration);
    }

    @PostConstruct
    public void init() throws Exception {
        usersDAO.init();
    }

    @Override
    public boolean supportVirtualHosting() {
        return ldapConfiguration.supportsVirtualHosting();
    }

    @Override
    public boolean isAdministrator(Username username) throws UsersRepositoryException {
        assertValid(username);

        return ldapConfiguration.getAdministratorId()
            .map(ldapAdministratorAttribute -> ldapAdministratorAttribute.equals(username))
            .orElseGet(Throwing.supplier(() -> super.isAdministrator(username)));
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }

    @Override
    public void assertValid(Username username) throws UsersRepositoryException {
        assertLocalPartValid(username);

        boolean localPartAsLoginUsernameSupported = ldapConfiguration.getResolveLocalPartAttribute().isPresent();
        if (!localPartAsLoginUsernameSupported) {
            assertDomainPartValid(username);
        }
    }

    @Override
    public Mono<Void> assertValidReactive(Username username) {
        try {
            assertLocalPartValid(username);
            boolean localPartAsLoginUsernameSupported = ldapConfiguration.getResolveLocalPartAttribute().isPresent();
            if (!localPartAsLoginUsernameSupported) {
                return assertDomainPartValidReactive(username);
            }
            return Mono.empty();
        } catch (InvalidUsernameException e) {
            return Mono.error(e);
        }
    }
}
