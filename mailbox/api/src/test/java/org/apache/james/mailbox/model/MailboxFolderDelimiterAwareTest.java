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

package org.apache.james.mailbox.model;

import org.apache.james.core.Username;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

public abstract class MailboxFolderDelimiterAwareTest {
    public abstract char folderDelimiter();

    static char initialFolderDelimiter;

    @BeforeEach
    public void setUp() {
        initialFolderDelimiter = MailboxConstants.FOLDER_DELIMITER;
        MailboxConstants.FOLDER_DELIMITER = folderDelimiter();
    }

    @AfterEach
    public void tearDown() {
        MailboxConstants.FOLDER_DELIMITER = initialFolderDelimiter;
    }

    public static String adjustToActiveFolderDelimiter(String valueWithDots) {
        return valueWithDots.replace('.', MailboxConstants.FOLDER_DELIMITER);
    }

    /**
     * See {@link #adjustToActiveFolderDelimiter(String)}.
     */
    public static Username adjustToActiveFolderDelimiter(Username username) {
        return Username.of(adjustToActiveFolderDelimiter(username.asString()));
    }
}
