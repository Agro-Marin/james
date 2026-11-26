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

package org.apache.james.fetchmail;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StoreProcessor extends ProcessorAbstract {
    private static final Logger LOGGER = LoggerFactory.getLogger(StoreProcessor.class);

    /**
     * Constructor for StoreProcessor.
     * 
     * @param account
     */
    protected StoreProcessor(Account account) {
        super(account);
    }

    @Override
    public void process() throws MessagingException {
        Store store = null;
        Folder folder;

        LOGGER.info("Starting fetching mail from server '{}' for user '{}' in folder '{}'", getHost(), getUser(), getJavaMailFolderName());

        try {
            store = getSession().getStore(getJavaMailProviderName());

            if (getHost() != null || getUser() != null || getPassword() != null) {
                store.connect(getHost(), getUser(), getPassword());
            } else {
                store.connect();
            }

            folder = store.getFolder(getJavaMailFolderName());
            if (folder == null) {
                LOGGER.error("{} No default folder", getFetchTaskName());
            }

            new FolderProcessor(folder, getAccount()).process();

        } catch (MessagingException ex) {
            LOGGER.error("A MessagingException has terminated processing of this Folder", ex);
        } finally {
            try {
                if (null != store && store.isConnected()) {
                    store.close();
                }
            } catch (MessagingException ex) {
                LOGGER.error("A MessagingException occurred while closing the Store", ex);
            }
            LOGGER.info("Finished fetching mail from server '{}' for user '{}' in folder '{}'", getHost(), getUser(), getJavaMailFolderName());
        }
    }

}
