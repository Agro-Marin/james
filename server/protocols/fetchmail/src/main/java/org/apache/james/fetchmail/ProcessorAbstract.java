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

import java.util.List;
import java.util.Set;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;

import org.apache.james.core.MailAddress;
import org.apache.james.dnsservice.api.DNSService;
import org.apache.james.queue.api.MailQueue;
import org.apache.james.user.api.UsersRepository;

public abstract class ProcessorAbstract {
    private String fieldAttributePrefix;

    private Account fieldAccount;

    private ProcessorAbstract() {
        super();
    }

    protected ProcessorAbstract(Account account) {
        this();
        setAccount(account);
    }

    protected String getDefaultDomainName() {
        return getConfiguration().getDefaultDomainName();
    }

    protected String getDefaultLocalPart() {
        return "FETCHMAIL-SERVICE";
    }

    protected List<String> getDeferredRecipientNotFoundMessageIDs() {
        return getAccount().getDeferredRecipientNotFoundMessageIDs();
    }

    protected String getFetchTaskName() {
        return getConfiguration().getFetchTaskName();
    }

    protected String getHost() {
        return getConfiguration().getHost();
    }

    protected String getJavaMailFolderName() {
        return getConfiguration().getJavaMailFolderName();
    }

    protected String getJavaMailProviderName() {
        return getConfiguration().getJavaMailProviderName();
    }

    protected String getPassword() {
        return getAccount().getPassword();
    }

    protected MailAddress getRecipient() {
        return getAccount().getRecipient();
    }

    protected int getRemoteReceivedHeaderIndex() {
        return getConfiguration().getRemoteReceivedHeaderIndex();
    }

    protected DNSService getDNSServer() {
        return getConfiguration().getDNSServer();
    }

    protected Session getSession() {
        return getAccount().getSession();
    }

    protected UsersRepository getLocalUsers() {
        return getConfiguration().getLocalUsers();
    }

    protected String getUser() {
        return getAccount().getUser();
    }

    protected boolean isFetchAll() {
        return getConfiguration().isFetchAll();
    }

    protected boolean isDeferRecipientNotFound() {
        return getConfiguration().isDeferRecipientNotFound();
    }

    protected boolean isIgnoreRecipientHeader() {
        return getAccount().isIgnoreRecipientHeader();
    }

    protected String getCustomRecipientHeader() {
        return getAccount().getCustomRecipientHeader();
    }

    protected boolean isLeave() {
        return getConfiguration().isLeave();
    }

    protected boolean isMarkSeen() {
        return getConfiguration().isMarkSeen();
    }

    protected boolean isLeaveBlacklisted() {
        return getConfiguration().isLeaveBlacklisted();
    }

    protected boolean isLeaveRemoteRecipient() {
        return getConfiguration().isLeaveRemoteRecipient();
    }

    protected boolean isLeaveUserUndefined() {
        return getConfiguration().isLeaveUserUndefined();
    }

    protected boolean isLeaveRemoteReceivedHeaderInvalid() {
        return getConfiguration().isLeaveRemoteReceivedHeaderInvalid();
    }

    protected boolean isLeaveMaxMessageSizeExceeded() {
        return getConfiguration().isLeaveMaxMessageSizeExceeded();
    }

    protected boolean isLeaveUndeliverable() {
        return getConfiguration().isLeaveUndeliverable();
    }

    protected boolean isRejectUserUndefined() {
        return getConfiguration().isRejectUserUndefined();
    }

    protected boolean isRejectRemoteReceivedHeaderInvalid() {
        return getConfiguration().isRejectRemoteReceivedHeaderInvalid();
    }

    protected boolean isRejectMaxMessageSizeExceeded() {
        return getConfiguration().isRejectMaxMessageSizeExceeded();
    }

    protected boolean isRejectBlacklisted() {
        return getConfiguration().isRejectBlacklisted();
    }

    protected boolean isRejectRemoteRecipient() {
        return getConfiguration().isRejectRemoteRecipient();
    }

    protected boolean isMarkBlacklistedSeen() {
        return getConfiguration().isMarkBlacklistedSeen();
    }

    protected boolean isMarkRecipientNotFoundSeen() {
        return getConfiguration().isMarkRecipientNotFoundSeen();
    }

    protected boolean isLeaveRecipientNotFound() {
        return getConfiguration().isLeaveRecipientNotFound();
    }

    protected boolean isRejectRecipientNotFound() {
        return getConfiguration().isRejectRecipientNotFound();
    }

    protected boolean isMarkRemoteRecipientSeen() {
        return getConfiguration().isMarkRemoteRecipientSeen();
    }

    protected boolean isMarkUserUndefinedSeen() {
        return getConfiguration().isMarkUserUndefinedSeen();
    }

    protected boolean isMarkRemoteReceivedHeaderInvalidSeen() {
        return getConfiguration().isMarkRemoteReceivedHeaderInvalidSeen();
    }

    protected boolean isMarkMaxMessageSizeExceededSeen() {
        return getConfiguration().isMarkMaxMessageSizeExceededSeen();
    }

    protected boolean isMarkUndeliverableSeen() {
        return getConfiguration().isMarkUndeliverableSeen();
    }

    protected boolean isOpenReadOnly() {
        return getConfiguration().isOpenReadOnly();
    }

    protected boolean isRecurse() {
        return getConfiguration().isRecurse();
    }

    public abstract void process() throws MessagingException;

    protected Set<MailAddress> getBlacklist() {
        return getConfiguration().getBlacklist();
    }

    protected ParsedConfiguration getConfiguration() {
        return getAccount().getParsedConfiguration();
    }

    protected String getAttributePrefix() {
        String value;
        if (null == (value = getAttributePrefixBasic())) {
            updateAttributePrefix();
            return getAttributePrefix();
        }
        return value;
    }

    private String getAttributePrefixBasic() {
        return fieldAttributePrefix;
    }

    protected String computeAttributePrefix() {
        return getClass().getPackage().getName() + ".";
    }

    protected void setAttributePrefix(String attributePrefix) {
        fieldAttributePrefix = attributePrefix;
    }

    protected void updateAttributePrefix() {
        setAttributePrefix(computeAttributePrefix());
    }

    public Account getAccount() {
        return fieldAccount;
    }

    protected void setAccount(Account account) {
        fieldAccount = account;
    }

    protected int getMaxMessageSizeLimit() {
        return getConfiguration().getMaxMessageSizeLimit();
    }

    protected MailQueue getMailQueue() {
        return getConfiguration().getMailQueue();
    }

}
