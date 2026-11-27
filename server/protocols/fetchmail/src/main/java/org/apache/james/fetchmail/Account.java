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

import java.util.ArrayList;
import java.util.List;

import jakarta.mail.Session;
import jakarta.mail.internet.ParseException;

import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.james.core.MailAddress;

class Account implements Comparable<Account> {
    private static final int DEFAULT_INITIAL_SIZE_OF_DEFERRED_RECIPIENT_ARRAY = 16;

    private String fieldPassword;

    private MailAddress fieldRecipient;

    private String fieldUser;

    private ParsedConfiguration fieldParsedConfiguration;

    private List<String> fieldDeferredRecipientNotFoundMessageIDs;

    private int fieldSequenceNumber;

    private boolean fieldIgnoreRecipientHeader;

    private Session fieldSession;

    private String customRecipientHeader;

    private Account() {
        super();
    }


    public Account(int sequenceNumber, ParsedConfiguration parsedConfiguration, String user, String password, String recipient, boolean ignoreRecipientHeader, String customRecipientHeader, Session session) throws ConfigurationException {
        this();
        setSequenceNumber(sequenceNumber);
        setParsedConfiguration(parsedConfiguration);
        setUser(user);
        setPassword(password);
        setRecipient(recipient);
        setIgnoreRecipientHeader(ignoreRecipientHeader);
        setCustomRecipientHeader(customRecipientHeader);
        setSession(session);
    }

    public String getCustomRecipientHeader() {
        return this.customRecipientHeader;
    }

    public String getPassword() {
        return fieldPassword;
    }

    public MailAddress getRecipient() {
        return fieldRecipient;
    }

    public String getUser() {
        return fieldUser;
    }

    public void setCustomRecipientHeader(String customRecipientHeader) {
        this.customRecipientHeader = customRecipientHeader;
    }

    protected void setPassword(String password) {
        fieldPassword = password;
    }

    protected void setRecipient(MailAddress recipient) {
        fieldRecipient = recipient;
    }

    protected void setRecipient(String recipient) throws ConfigurationException {
        if (null == recipient) {
            fieldRecipient = null;
            return;
        }

        try {
            setRecipient(new MailAddress(recipient));
        } catch (ParseException pe) {
            throw new ConfigurationException("Invalid recipient address specified: " + recipient);
        }
    }

    protected void setUser(String user) {
        fieldUser = user;
    }

    protected void setIgnoreRecipientHeader(boolean ignoreRecipientHeader) {
        fieldIgnoreRecipientHeader = ignoreRecipientHeader;
    }

    public boolean isIgnoreRecipientHeader() {
        return fieldIgnoreRecipientHeader;
    }

    public int getSequenceNumber() {
        return fieldSequenceNumber;
    }

    protected void setSequenceNumber(int sequenceNumber) {
        fieldSequenceNumber = sequenceNumber;
    }

    @Override
    public int compareTo(Account account) {
        return getSequenceNumber() - account.getSequenceNumber();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final Account other = (Account) obj;
        return getSequenceNumber() == other.getSequenceNumber();
    }

    @Override
    public int hashCode() {
        return 31 * 17 + getSequenceNumber();
    }

    public List<String> getDeferredRecipientNotFoundMessageIDs() {
        List<String> messageIDs;
        if (null == (messageIDs = getDeferredRecipientNotFoundMessageIDsBasic())) {
            updateDeferredRecipientNotFoundMessageIDs();
            return getDeferredRecipientNotFoundMessageIDs();
        }
        return messageIDs;
    }

    private List<String> getDeferredRecipientNotFoundMessageIDsBasic() {
        return fieldDeferredRecipientNotFoundMessageIDs;
    }

    protected List<String> computeDeferredRecipientNotFoundMessageIDs() {
        return new ArrayList<>(DEFAULT_INITIAL_SIZE_OF_DEFERRED_RECIPIENT_ARRAY);
    }

    protected void updateDeferredRecipientNotFoundMessageIDs() {
        setDeferredRecipientNotFoundMessageIDs(computeDeferredRecipientNotFoundMessageIDs());
    }

    protected void setDeferredRecipientNotFoundMessageIDs(List<String> defferedRecipientNotFoundMessageIDs) {
        fieldDeferredRecipientNotFoundMessageIDs = defferedRecipientNotFoundMessageIDs;
    }

    public ParsedConfiguration getParsedConfiguration() {
        return fieldParsedConfiguration;
    }

    protected void setParsedConfiguration(ParsedConfiguration parsedConfiguration) {
        fieldParsedConfiguration = parsedConfiguration;
    }

    public Session getSession() {
        return fieldSession;
    }

    protected void setSession(Session session) {
        fieldSession = session;
    }

}
