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

package org.apache.james.user.lib.model;

import java.io.Serializable;

import org.apache.james.core.Username;
import org.apache.james.user.api.model.User;

public class DefaultUser implements User, Serializable {

    private static final long serialVersionUID = 5178048915868531270L;

    private final Username userName;
    private String hashedPassword;
    private Algorithm currentAlgorithm;
    private final Algorithm preferredAlgorithm;

    public DefaultUser(Username name, Algorithm verifyAlg, Algorithm updateAlg) {
        userName = name;
        currentAlgorithm = verifyAlg;
        preferredAlgorithm = updateAlg;
    }

    public DefaultUser(Username name, String passwordHash, Algorithm verifyAlg, Algorithm updateAlg) {
        userName = name;
        hashedPassword = passwordHash;
        currentAlgorithm = verifyAlg;
        preferredAlgorithm = updateAlg;
    }

    @Override
    public Username getUserName() {
        return userName;
    }

    @Override
    public boolean verifyPassword(String pass) {
        String hashGuess = digestString(pass, currentAlgorithm, userName.asString());
        return hashedPassword.equals(hashGuess);
    }

    @Override
    public boolean setPassword(String newPass) {
        hashedPassword = digestString(newPass, preferredAlgorithm, userName.asString());
        currentAlgorithm = preferredAlgorithm;
        return true;
    }



    public String getHashedPassword() {
        return hashedPassword;
    }

    public Algorithm getHashAlgorithm() {
        return currentAlgorithm;
    }

    static String digestString(String pass, Algorithm algorithm, String salt) {
        return algorithm.digest(pass, salt);
    }
}
