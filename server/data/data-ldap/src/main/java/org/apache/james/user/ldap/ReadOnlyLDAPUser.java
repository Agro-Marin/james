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

import org.apache.james.core.Username;
import org.apache.james.user.api.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.base.Strings;
import com.unboundid.ldap.sdk.BindResult;
import com.unboundid.ldap.sdk.DN;
import com.unboundid.ldap.sdk.LDAPBindException;
import com.unboundid.ldap.sdk.LDAPConnectionPool;
import com.unboundid.ldap.sdk.ResultCode;

public class ReadOnlyLDAPUser implements User {
    public static final Logger LOGGER = LoggerFactory.getLogger(ReadOnlyLDAPUser.class);

    private final Username userName;

    private final DN userDN;

    private final LDAPConnectionPool connectionPool;

    public ReadOnlyLDAPUser(Username userName, DN userDN, LDAPConnectionPool connectionPool) {
        this.userName = userName;
        this.userDN = userDN;
        this.connectionPool = connectionPool;
    }

    @Override
    public Username getUserName() {
        return userName;
    }

    @Override
    public boolean setPassword(String newPass) {
        return false;
    }

    @Override
    public boolean verifyPassword(String password) {
        if (Strings.isNullOrEmpty(password)) {
            LOGGER.info("Error. Password is empty for {}", userName.asString());
            return false;
        }

        try {
            BindResult bindResult = connectionPool.bindAndRevertAuthentication(userDN.toString(), password);
            return bindResult.getResultCode() == ResultCode.SUCCESS;
        } catch (LDAPBindException e) {
            LOGGER.info("Error binding LDAP for {}: {}", userName.asString(), e.getMessage());
            return false;
        } catch (Exception e) {
            LOGGER.error("Unexpected error upon authentication for {}", userName.asString(), e);
            return false;
        }
    }
}
