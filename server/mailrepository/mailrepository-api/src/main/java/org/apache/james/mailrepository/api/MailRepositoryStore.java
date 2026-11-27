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

package org.apache.james.mailrepository.api;

import java.util.Optional;
import java.util.stream.Stream;

public interface MailRepositoryStore {

    MailRepository select(MailRepositoryUrl url) throws MailRepositoryStoreException;

    Optional<Protocol> defaultProtocol();

    default MailRepository create(MailRepositoryUrl url) throws MailRepositoryStoreException {
        return select(url);
    }

    Optional<MailRepository> get(MailRepositoryUrl url) throws MailRepositoryStoreException;

    Stream<MailRepository> getByPath(MailRepositoryPath path) throws MailRepositoryStoreException;

    Stream<MailRepositoryUrl> getUrls();

    default Stream<MailRepositoryPath> getPaths() {
        return getUrls()
            .map(MailRepositoryUrl::getPath)
            .sorted()
            .distinct();
    }

    class MailRepositoryStoreException extends Exception {
        public MailRepositoryStoreException(String msg, Throwable t) {
            super(msg, t);
        }

        public MailRepositoryStoreException(String msg) {
            super(msg);
        }
    }

    class UnsupportedRepositoryStoreException extends MailRepositoryStoreException {
        public UnsupportedRepositoryStoreException(String msg, Throwable t) {
            super(msg, t);
        }

        public UnsupportedRepositoryStoreException(String msg) {
            super(msg);
        }
    }
}
