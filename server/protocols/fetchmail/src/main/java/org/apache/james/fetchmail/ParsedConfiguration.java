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

import java.net.UnknownHostException;
import java.util.HashSet;
import java.util.Set;
import java.util.StringTokenizer;

import jakarta.mail.internet.ParseException;

import org.apache.commons.configuration2.HierarchicalConfiguration;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.configuration2.tree.ImmutableNode;
import org.apache.james.core.Domain;
import org.apache.james.core.MailAddress;
import org.apache.james.dnsservice.api.DNSService;
import org.apache.james.domainlist.api.DomainList;
import org.apache.james.domainlist.api.DomainListException;
import org.apache.james.queue.api.MailQueue;
import org.apache.james.user.api.UsersRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParsedConfiguration {
    private static final Logger LOGGER = LoggerFactory.getLogger(ParsedConfiguration.class);

    private String fieldJavaMailFolderName = "INBOX";

    private String fieldJavaMailProviderName = "pop3";

    public String getJavaMailFolderName() {
        return fieldJavaMailFolderName;
    }

    public String getJavaMailProviderName() {
        return fieldJavaMailProviderName;
    }

    protected void setJavaMailFolderName(String javaMailFolderName) {
        fieldJavaMailFolderName = javaMailFolderName;
    }

    protected void setJavaMailProviderName(String javaMailProviderName) {
        fieldJavaMailProviderName = javaMailProviderName;
    }

    private boolean fieldFetchAll = false;

    private String fieldFetchTaskName;

    private String fieldHost;

    private boolean fieldLeave = false;

    private boolean fieldLeaveBlacklisted = true;

    private boolean fieldLeaveRemoteRecipient = true;

    private boolean fieldLeaveUserUndefined = true;

    private boolean fieldLeaveUndeliverable = true;

    private boolean fieldMarkSeen = true;

    private boolean fieldMarkBlacklistedSeen = false;

    private boolean fieldMarkRemoteRecipientSeen = false;

    private boolean fieldMarkUserUndefinedSeen = false;

    private boolean fieldMarkUndeliverableSeen = false;

    private boolean fieldDeferRecipientNotFound = false;

    private boolean fieldRecurse = false;

    private String fieldDefaultDomainName;

    private boolean fieldRejectUserUndefined;

    private int fieldRemoteReceivedHeaderIndex = -1;

    private boolean fieldLeaveRemoteReceivedHeaderInvalid = true;

    private boolean fieldMarkRemoteReceivedHeaderInvalidSeen = false;

    private boolean fieldRejectRemoteReceivedHeaderInvalid;

    private boolean fieldRejectRecipientNotFound;

    private boolean fieldLeaveRecipientNotFound;

    private boolean fieldMarkRecipientNotFoundSeen;

    private boolean fieldRejectBlacklisted;

    private boolean fieldRejectRemoteRecipient;

    private Set<MailAddress> fieldBlacklist;

    private int fieldMaxMessageSizeLimit = 0;

    private boolean fieldRejectMaxMessageSizeExceeded;

    private boolean fieldLeaveMaxMessageSizeExceeded;

    private boolean fieldMarkMaxMessageSizeExceededSeen;

    private UsersRepository fieldLocalUsers;

    private DNSService dnsServer;

    private MailQueue queue;

    private DomainList domainList;

    private ParsedConfiguration() {
        super();
    }

    public ParsedConfiguration(HierarchicalConfiguration<ImmutableNode> configuration, UsersRepository localUsers, DNSService dnsServer, DomainList domainList, MailQueue queue) throws ConfigurationException {
        this();
        setLocalUsers(localUsers);
        setDNSServer(dnsServer);
        setDomainList(domainList);
        setMailQueue(queue);
        configure(configuration);
    }

    protected void configure(HierarchicalConfiguration<ImmutableNode> conf) throws ConfigurationException {
        setHost(conf.getString("host"));

        setFetchTaskName(conf.getString("[@name]"));
        setJavaMailProviderName(conf.getString("javaMailProviderName"));
        setJavaMailFolderName(conf.getString("javaMailFolderName"));
        setRecurse(conf.getBoolean("recursesubfolders"));

        HierarchicalConfiguration<ImmutableNode> recipientNotFound = conf.configurationAt("recipientnotfound");
        setDeferRecipientNotFound(recipientNotFound.getBoolean("[@defer]"));
        setRejectRecipientNotFound(recipientNotFound.getBoolean("[@reject]"));
        setLeaveRecipientNotFound(recipientNotFound.getBoolean("[@leaveonserver]"));
        setMarkRecipientNotFoundSeen(recipientNotFound.getBoolean("[@markseen]"));
        setDefaultDomainName(conf.getString("defaultdomain", "localhost"));

        setFetchAll(conf.getBoolean("fetchall"));

        HierarchicalConfiguration<ImmutableNode> fetched = conf.configurationAt("fetched");
        setLeave(fetched.getBoolean("[@leaveonserver]"));
        setMarkSeen(fetched.getBoolean("[@markseen]"));

        HierarchicalConfiguration<ImmutableNode> remoterecipient = conf.configurationAt("remoterecipient");
        setRejectRemoteRecipient(remoterecipient.getBoolean("[@reject]"));
        setLeaveRemoteRecipient(remoterecipient.getBoolean("[@leaveonserver]"));
        setMarkRemoteRecipientSeen(remoterecipient.getBoolean("[@markseen]"));

        HierarchicalConfiguration<ImmutableNode> blacklist = conf.configurationAt("blacklist");
        setBlacklist(conf.getString("blacklist", ""));
        setRejectBlacklisted(blacklist.getBoolean("[@reject]"));
        setLeaveBlacklisted(blacklist.getBoolean("[@leaveonserver]"));
        setMarkBlacklistedSeen(blacklist.getBoolean("[@markseen]"));

        HierarchicalConfiguration<ImmutableNode> userundefined = conf.configurationAt("userundefined");
        setRejectUserUndefined(userundefined.getBoolean("[@reject]"));
        setLeaveUserUndefined(userundefined.getBoolean("[@leaveonserver]"));
        setMarkUserUndefinedSeen(userundefined.getBoolean("[@markseen]"));

        HierarchicalConfiguration<ImmutableNode> undeliverable = conf.configurationAt("undeliverable");
        setLeaveUndeliverable(undeliverable.getBoolean("[@leaveonserver]"));
        setMarkUndeliverableSeen(undeliverable.getBoolean("[@markseen]"));

        if (conf.getKeys("remotereceivedheader").hasNext()) {
            HierarchicalConfiguration<ImmutableNode> remotereceivedheader = conf.configurationAt("remotereceivedheader");

            setRemoteReceivedHeaderIndex(remotereceivedheader.getInt("[@index]"));
            setRejectRemoteReceivedHeaderInvalid(remotereceivedheader.getBoolean("[@reject]"));
            setLeaveRemoteReceivedHeaderInvalid(remotereceivedheader.getBoolean("[@leaveonserver]"));
            setMarkRemoteReceivedHeaderInvalidSeen(remotereceivedheader.getBoolean("[@markseen]"));
        }

        if (conf.getKeys("maxmessagesize").hasNext()) {
            HierarchicalConfiguration<ImmutableNode> maxmessagesize = conf.configurationAt("maxmessagesize");

            setMaxMessageSizeLimit(maxmessagesize.getInt("[@limit]") * 1024);
            setRejectMaxMessageSizeExceeded(maxmessagesize.getBoolean("[@reject]"));
            setLeaveMaxMessageSizeExceeded(maxmessagesize.getBoolean("[@leaveonserver]"));
            setMarkMaxMessageSizeExceededSeen(maxmessagesize.getBoolean("[@markseen]"));
        }

        LOGGER.info("Configured FetchMail fetch task {}", getFetchTaskName());
    }

    public boolean isFetchAll() {
        return fieldFetchAll;
    }

    public String getFetchTaskName() {
        return fieldFetchTaskName;
    }

    public String getHost() {
        return fieldHost;
    }

    public boolean isLeave() {
        return fieldLeave;
    }

    public boolean isMarkSeen() {
        return fieldMarkSeen;
    }

    protected boolean isOpenReadOnly() {
        return isLeave() && !isMarkSeen() && isLeaveBlacklisted() && !isMarkBlacklistedSeen() && isLeaveRemoteRecipient() && !isMarkRemoteRecipientSeen() && isLeaveUserUndefined() && !isMarkUserUndefinedSeen() && isLeaveUndeliverable() && !isMarkUndeliverableSeen()
                && isLeaveMaxMessageSizeExceeded() && !isMarkMaxMessageSizeExceededSeen() && isLeaveRemoteReceivedHeaderInvalid() && !isMarkRemoteReceivedHeaderInvalidSeen();
    }

    public boolean isRecurse() {
        return fieldRecurse;
    }

    protected void setFetchAll(boolean fetchAll) {
        fieldFetchAll = fetchAll;
    }

    protected void setFetchTaskName(String fetchTaskName) {
        fieldFetchTaskName = fetchTaskName;
    }

    protected void setHost(String host) {
        fieldHost = host;
    }

    protected void setLeave(boolean keep) {
        fieldLeave = keep;
    }

    protected void setMarkSeen(boolean markSeen) {
        fieldMarkSeen = markSeen;
    }

    protected void setRecurse(boolean recurse) {
        fieldRecurse = recurse;
    }

    public UsersRepository getLocalUsers() {
        return fieldLocalUsers;
    }

    protected void setLocalUsers(UsersRepository localUsers) {
        fieldLocalUsers = localUsers;
    }

    public DNSService getDNSServer() {
        return dnsServer;
    }

    protected void setDNSServer(DNSService dnsServer) {
        this.dnsServer = dnsServer;
    }

    public boolean isLeaveBlacklisted() {
        return fieldLeaveBlacklisted;
    }

    public boolean isMarkBlacklistedSeen() {
        return fieldMarkBlacklistedSeen;
    }

    protected void setLeaveBlacklisted(boolean keepRejected) {
        fieldLeaveBlacklisted = keepRejected;
    }

    protected void setMarkBlacklistedSeen(boolean markRejectedSeen) {
        fieldMarkBlacklistedSeen = markRejectedSeen;
    }

    public Set<MailAddress> getBlacklist() {
        return fieldBlacklist;
    }

    protected void setBlacklist(Set<MailAddress> blacklist) {
        fieldBlacklist = blacklist;
    }

    protected void setBlacklist(String blacklistValue) throws ConfigurationException {
        StringTokenizer st = new StringTokenizer(blacklistValue, ", \t", false);
        Set<MailAddress> blacklist = new HashSet<>();
        String token = null;
        while (st.hasMoreTokens()) {
            try {
                token = st.nextToken();
                blacklist.add(new MailAddress(token));
            } catch (ParseException pe) {
                throw new ConfigurationException("Invalid blacklist mail address specified: " + token);
            }
        }
        setBlacklist(blacklist);
    }

    public boolean isRejectUserUndefined() {
        return fieldRejectUserUndefined;
    }

    protected void setRejectUserUndefined(boolean localRecipientsOnly) {
        fieldRejectUserUndefined = localRecipientsOnly;
    }

    public boolean isMarkUserUndefinedSeen() {
        return fieldMarkUserUndefinedSeen;
    }

    protected void setMarkUserUndefinedSeen(boolean markExternalSeen) {
        fieldMarkUserUndefinedSeen = markExternalSeen;
    }

    public boolean isLeaveUserUndefined() {
        return fieldLeaveUserUndefined;
    }

    protected void setLeaveUserUndefined(boolean leaveExternal) {
        fieldLeaveUserUndefined = leaveExternal;
    }

    public boolean isLeaveRemoteRecipient() {
        return fieldLeaveRemoteRecipient;
    }

    public boolean isMarkRemoteRecipientSeen() {
        return fieldMarkRemoteRecipientSeen;
    }

    protected void setLeaveRemoteRecipient(boolean leaveRemoteRecipient) {
        fieldLeaveRemoteRecipient = leaveRemoteRecipient;
    }

    protected void setMarkRemoteRecipientSeen(boolean markRemoteRecipientSeen) {
        fieldMarkRemoteRecipientSeen = markRemoteRecipientSeen;
    }

    public boolean isRejectRemoteRecipient() {
        return fieldRejectRemoteRecipient;
    }

    protected void setRejectRemoteRecipient(boolean rejectRemoteRecipient) {
        fieldRejectRemoteRecipient = rejectRemoteRecipient;
    }

    public String getDefaultDomainName() {
        String defaultDomainName;
        if (null == (defaultDomainName = getDefaultDomainNameBasic())) {
            updateDefaultDomainName();
            return getDefaultDomainName();
        }
        return defaultDomainName;
    }

    private String getDefaultDomainNameBasic() {
        return fieldDefaultDomainName;
    }

    protected void setDefaultDomainName(String defaultDomainName) throws ConfigurationException {
        validateDefaultDomainName(defaultDomainName);
        setDefaultDomainNameBasic(defaultDomainName);
    }

    private void setDefaultDomainNameBasic(String defaultDomainName) {
        fieldDefaultDomainName = defaultDomainName;
    }

    protected void validateDefaultDomainName(String defaultDomainName) throws ConfigurationException {
        try {
            if (!getDomainList().containsDomain(Domain.of(defaultDomainName))) {
                throw new ConfigurationException("Default domain name is not a local server: " + defaultDomainName);
            }
        } catch (DomainListException e) {
            throw new ConfigurationException("Unable to access DomainList", e);
        }
    }

    protected String computeDefaultDomainName() {
        String hostName;
        try {
            hostName = getDNSServer().getLocalHost().getCanonicalHostName();
        } catch (UnknownHostException ue) {
            hostName = "localhost";
        }
        return hostName;
    }

    protected void updateDefaultDomainName() {
        setDefaultDomainNameBasic(computeDefaultDomainName());
    }

    public boolean isLeaveUndeliverable() {
        return fieldLeaveUndeliverable;
    }

    public boolean isMarkUndeliverableSeen() {
        return fieldMarkUndeliverableSeen;
    }

    protected void setLeaveUndeliverable(boolean leaveUndeliverable) {
        fieldLeaveUndeliverable = leaveUndeliverable;
    }

    protected void setMarkUndeliverableSeen(boolean markUndeliverableSeen) {
        fieldMarkUndeliverableSeen = markUndeliverableSeen;
    }

    public boolean isRejectBlacklisted() {
        return fieldRejectBlacklisted;
    }

    protected void setRejectBlacklisted(boolean rejectBlacklisted) {
        fieldRejectBlacklisted = rejectBlacklisted;
    }

    public boolean isLeaveRecipientNotFound() {
        return fieldLeaveRecipientNotFound;
    }

    public boolean isMarkRecipientNotFoundSeen() {
        return fieldMarkRecipientNotFoundSeen;
    }

    public boolean isRejectRecipientNotFound() {
        return fieldRejectRecipientNotFound;
    }

    protected void setLeaveRecipientNotFound(boolean leaveRecipientNotFound) {
        fieldLeaveRecipientNotFound = leaveRecipientNotFound;
    }

    protected void setMarkRecipientNotFoundSeen(boolean markRecipientNotFoundSeen) {
        fieldMarkRecipientNotFoundSeen = markRecipientNotFoundSeen;
    }

    protected void setRejectRecipientNotFound(boolean rejectRecipientNotFound) {
        fieldRejectRecipientNotFound = rejectRecipientNotFound;
    }

    public boolean isDeferRecipientNotFound() {
        return fieldDeferRecipientNotFound;
    }

    protected void setDeferRecipientNotFound(boolean deferRecipientNotFound) {
        fieldDeferRecipientNotFound = deferRecipientNotFound;
    }

    public int getRemoteReceivedHeaderIndex() {
        return fieldRemoteReceivedHeaderIndex;
    }

    protected void setRemoteReceivedHeaderIndex(int remoteReceivedHeaderIndex) {
        fieldRemoteReceivedHeaderIndex = remoteReceivedHeaderIndex;
    }

    public boolean isLeaveMaxMessageSizeExceeded() {
        return fieldLeaveMaxMessageSizeExceeded;
    }

    public boolean isMarkMaxMessageSizeExceededSeen() {
        return fieldMarkMaxMessageSizeExceededSeen;
    }

    public int getMaxMessageSizeLimit() {
        return fieldMaxMessageSizeLimit;
    }

    public boolean isRejectMaxMessageSizeExceeded() {
        return fieldRejectMaxMessageSizeExceeded;
    }

    protected void setLeaveMaxMessageSizeExceeded(boolean leaveMaxMessageSize) {
        fieldLeaveMaxMessageSizeExceeded = leaveMaxMessageSize;
    }

    protected void setMarkMaxMessageSizeExceededSeen(boolean markMaxMessageSizeSeen) {
        fieldMarkMaxMessageSizeExceededSeen = markMaxMessageSizeSeen;
    }

    protected void setMaxMessageSizeLimit(int maxMessageSizeLimit) {
        fieldMaxMessageSizeLimit = maxMessageSizeLimit;
    }

    protected void setRejectMaxMessageSizeExceeded(boolean rejectMaxMessageSize) {
        fieldRejectMaxMessageSizeExceeded = rejectMaxMessageSize;
    }

    public boolean isLeaveRemoteReceivedHeaderInvalid() {
        return fieldLeaveRemoteReceivedHeaderInvalid;
    }

    public boolean isMarkRemoteReceivedHeaderInvalidSeen() {
        return fieldMarkRemoteReceivedHeaderInvalidSeen;
    }

    public boolean isRejectRemoteReceivedHeaderInvalid() {
        return fieldRejectRemoteReceivedHeaderInvalid;
    }

    protected void setLeaveRemoteReceivedHeaderInvalid(boolean leaveRemoteReceivedHeaderInvalid) {
        fieldLeaveRemoteReceivedHeaderInvalid = leaveRemoteReceivedHeaderInvalid;
    }

    protected void setMarkRemoteReceivedHeaderInvalidSeen(boolean markRemoteReceivedHeaderInvalidSeen) {
        fieldMarkRemoteReceivedHeaderInvalidSeen = markRemoteReceivedHeaderInvalidSeen;
    }

    protected void setRejectRemoteReceivedHeaderInvalid(boolean rejectRemoteReceivedHeaderInvalid) {
        fieldRejectRemoteReceivedHeaderInvalid = rejectRemoteReceivedHeaderInvalid;
    }

    public void setMailQueue(MailQueue queue) {
        this.queue = queue;
    }

    public MailQueue getMailQueue() {
        return queue;
    }

    public DomainList getDomainList() {
        return domainList;
    }

    public void setDomainList(DomainList domainList) {
        this.domainList = domainList;
    }
}
