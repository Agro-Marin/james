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
import java.util.Enumeration;
import java.util.StringTokenizer;

import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.ParseException;

import org.apache.james.core.MailAddress;
import org.apache.james.domainlist.api.DomainListException;
import org.apache.james.server.core.MailImpl;
import org.apache.james.user.api.UsersRepositoryException;
import org.apache.mailet.Attribute;
import org.apache.mailet.AttributeName;
import org.apache.mailet.AttributeValue;
import org.apache.mailet.Mail;
import org.apache.mailet.base.RFC2822Headers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageProcessor extends ProcessorAbstract {
    private static final Logger LOGGER = LoggerFactory.getLogger(MessageProcessor.class);

    private MimeMessage fieldMessageIn;

    private boolean fieldRecipientNotFound = false;

    private boolean fieldRemoteRecipient = true;

    private Boolean fieldRemoteReceivedHeaderInvalid;

    private boolean fieldUserUndefined = false;

    private Boolean fieldMaxMessageSizeExceeded;

    private static final String fieldRFC2822RECEIVEDHeaderFields = "from by via with id for ;";

    private boolean fieldBlacklistedRecipient = false;

    private String fieldRemoteDomain;

    private String fieldRemoteAddress;

    private String fieldRemoteHostName;

    private boolean fieldDefaultSenderLocalPart = false;

    private boolean fieldDefaultSenderDomainPart = false;

    private boolean fieldDefaultRemoteAddress = false;

    private MessageProcessor(Account account) {
        super(account);
    }


    MessageProcessor(MimeMessage messageIn, Account account) {
        this(account);
        setMessageIn(messageIn);
    }

    @Override
    public void process() throws MessagingException {
        LOGGER.debug("Attempting delivery of message with id. {}", getMessageIn().getMessageID());

        MailAddress intendedRecipient = getIntendedRecipient();
        setRecipientNotFound(null == intendedRecipient);

        if (isRecipientNotFound()) {
            if (isDeferRecipientNotFound()) {

                String messageID = getMessageIn().getMessageID();
                if (!getDeferredRecipientNotFoundMessageIDs().contains(messageID)) {
                    getDeferredRecipientNotFoundMessageIDs().add(messageID);
                    LOGGER.debug("Deferred processing of message for which the intended recipient could not be found. Message ID: {}", messageID);
                    return;
                } else {
                    getDeferredRecipientNotFoundMessageIDs().remove(messageID);
                    LOGGER.debug("Processing deferred message for which the intended recipient could not be found. Message ID: {}", messageID);
                }
            }

            if (isRejectRecipientNotFound()) {
                rejectRecipientNotFound();
                return;
            }
            intendedRecipient = getRecipient();
            StringBuilder messageBuffer = new StringBuilder("Intended recipient not found. Using configured recipient as new envelope recipient - ");
            messageBuffer.append(intendedRecipient);
            messageBuffer.append('.');
            logStatusInfo(messageBuffer.toString());
        }

        setBlacklistedRecipient(isBlacklistedRecipient(intendedRecipient));
        setRemoteRecipient(!isLocalServer(intendedRecipient));
        try {
            setUserUndefined(!isLocalRecipient(intendedRecipient));
        } catch (UsersRepositoryException e) {
            throw new MessagingException("Unable to access USersRepository", e);
        }

        if (isRejectBlacklisted() && isBlacklistedRecipient()) {
            rejectBlacklistedRecipient(intendedRecipient);
            return;
        }

        if (isRejectRemoteRecipient() && isRemoteRecipient()) {
            rejectRemoteRecipient(intendedRecipient);
            return;
        }

        if (isRejectUserUndefined() && isUserUndefined()) {
            rejectUserUndefined(intendedRecipient);
            return;
        }

        if (isRejectMaxMessageSizeExceeded() && isMaxMessageSizeExceeded()) {
            rejectMaxMessageSizeExceeded(getMessageIn().getSize());
            return;
        }

        if (isRejectRemoteReceivedHeaderInvalid() && isRemoteReceivedHeaderInvalid()) {
            rejectRemoteReceivedHeaderInvalid();
            return;
        }

        Mail mail;
        try {
            mail = createMail(createMessage(), intendedRecipient);
        } catch (ParseException ex) {
            handleParseException(ex);
            return;
        } catch (UnknownHostException ex) {
            handleUnknownHostException(ex);
            return;
        }

        addMailAttributes(mail);
        addErrorMessages(mail);

        if (isBouncing()) {
            handleBouncing(mail);
            return;
        }

        sendMail(mail);
    }

    protected void rejectRemoteRecipient(MailAddress recipient) throws MessagingException {
        if (!isLeaveRemoteRecipient()) {
            setMessageDeleted();
        }

        if (isMarkRemoteRecipientSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail intended for remote recipient: ");
        messageBuffer.append(recipient);
        messageBuffer.append('.');
        logStatusInfo(messageBuffer.toString());
    }

    protected void rejectBlacklistedRecipient(MailAddress recipient) throws MessagingException {
        if (!isLeaveBlacklisted()) {
            setMessageDeleted();
        }
        if (isMarkBlacklistedSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail intended for blacklisted recipient: ");
        messageBuffer.append(recipient);
        messageBuffer.append('.');
        logStatusInfo(messageBuffer.toString());
    }

    protected void rejectRecipientNotFound() throws MessagingException {
        if (!isLeaveRecipientNotFound()) {
            setMessageDeleted();
        }

        if (isMarkRecipientNotFoundSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail for which a sole intended recipient could not be found.");
        messageBuffer.append(" Recipients: ");
        Address[] allRecipients = getMessageIn().getAllRecipients();
        for (Address allRecipient : allRecipients) {
            messageBuffer.append(allRecipient);
            messageBuffer.append(' ');
        }
        messageBuffer.append('.');
        logStatusInfo(messageBuffer.toString());
    }

    protected void rejectUserUndefined(MailAddress recipient) throws MessagingException {
        if (!isLeaveUserUndefined()) {
            setMessageDeleted();
        }

        if (isMarkUserUndefinedSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail intended for undefined user: ");
        messageBuffer.append(recipient);
        messageBuffer.append('.');
        logStatusInfo(messageBuffer.toString());
    }

    protected void rejectMaxMessageSizeExceeded(int messageSize) throws MessagingException {
        if (!isLeaveMaxMessageSizeExceeded()) {
            setMessageDeleted();
        }

        if (isMarkMaxMessageSizeExceededSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail exceeding message size limit. Message size: ");
        messageBuffer.append(messageSize / 1024);
        messageBuffer.append("KB.");
        logStatusInfo(messageBuffer.toString());
    }

    protected void rejectRemoteReceivedHeaderInvalid() throws MessagingException {
        if (!isLeaveRemoteReceivedHeaderInvalid()) {
            setMessageDeleted();
        }

        if (isMarkRemoteReceivedHeaderInvalidSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Rejected mail with an invalid Received: header at index ");
        messageBuffer.append(getRemoteReceivedHeaderIndex());
        messageBuffer.append(".");
        logStatusInfo(messageBuffer.toString());
    }

    protected MimeMessage createMessage() throws MessagingException {
        MimeMessage messageOut;
        if (isMaxMessageSizeExceeded()) {
            messageOut = createEmptyMessage();
        } else {
            messageOut = new MimeMessage(getMessageIn());
        }

        messageOut.addHeader("X-fetched-from", getFetchTaskName());

        return messageOut;
    }

    protected MimeMessage createEmptyMessage() throws MessagingException {
        MimeMessage messageOut = new MimeMessage(getSession());

        Enumeration<String> headersInEnum = getMessageIn().getAllHeaderLines();
        while (headersInEnum.hasMoreElements()) {
            messageOut.addHeaderLine(headersInEnum.nextElement());
        }
        messageOut.setSubject(getMessageIn().getSubject());

        messageOut.setText("");

        messageOut.saveChanges();

        return messageOut;
    }

    protected Mail createMail(MimeMessage message, MailAddress recipient) throws MessagingException, UnknownHostException {
        MailImpl.Builder builder = MailImpl.builder()
            .name(MailImpl.getId())
            .sender(getSender())
            .addRecipient(recipient)
            .mimeMessage(message);

        try {
            builder.remoteAddr(getRemoteAddress());
            builder.remoteHost(getRemoteHostName());
            setDefaultRemoteAddress(false);
        } catch (UnknownHostException e) {
            if (!isRejectRemoteReceivedHeaderInvalid()) {
                builder.remoteAddr("127.0.0.1");
                builder.remoteHost("localhost");
                setDefaultRemoteAddress(true);
                logStatusInfo("Remote address could not be determined. Using localhost/127.0.0.1");
            } else {
                throw e;
            }
        }

        MailImpl mail = builder.build();
        logMailCreation(mail);
        return mail;
    }

    private void logMailCreation(MailImpl mail) {
        if (LOGGER.isDebugEnabled()) {
            StringBuilder messageBuffer = new StringBuilder("Created mail with name: ");
            messageBuffer.append(mail.getName());
            messageBuffer.append(", sender: ");
            messageBuffer.append(mail.getMaybeSender());
            messageBuffer.append(", recipients: ");
            for (Object o : mail.getRecipients()) {
                messageBuffer.append(o);
                messageBuffer.append(' ');
            }
            messageBuffer.append(", remote address: ");
            messageBuffer.append(mail.getRemoteAddr());
            messageBuffer.append(", remote host name: ");
            messageBuffer.append(mail.getRemoteHost());
            messageBuffer.append('.');
            LOGGER.debug(messageBuffer.toString());
        }
    }

    protected MailAddress getSender() throws MessagingException {
        String from;
        InternetAddress internetAddress;

        try {
            from = ((InternetAddress) getMessageIn().getFrom()[0]).getAddress().trim();
            setDefaultSenderLocalPart(false);
        } catch (Exception ignored) {
            from = getDefaultLocalPart();
            setDefaultSenderLocalPart(true);
            StringBuilder buffer = new StringBuilder(32);
            buffer.append("Sender localpart is absent. Using default value (");
            buffer.append(getDefaultLocalPart());
            buffer.append(')');
            logStatusInfo(buffer.toString());
        }

        if (from.indexOf('@') < 0) {
            StringBuilder fromBuffer = new StringBuilder(from);
            fromBuffer.append('@');
            fromBuffer.append(getDefaultDomainName());
            internetAddress = new InternetAddress(fromBuffer.toString());
            setDefaultSenderDomainPart(true);

            StringBuilder buffer = new StringBuilder(32);
            buffer.append("Sender domain is absent. Using default value (");
            buffer.append(getDefaultDomainName());
            buffer.append(')');
            logStatusInfo(buffer.toString());
        } else {
            internetAddress = new InternetAddress(from);
            setDefaultSenderDomainPart(false);
        }

        return new MailAddress(internetAddress);
    }

    protected String computeRemoteDomain() throws MessagingException {
        StringBuilder domainBuffer = new StringBuilder();
        String[] headers = null;

        if (getRemoteReceivedHeaderIndex() > -1) {
            headers = getMessageIn().getHeader(RFC2822Headers.RECEIVED);
        }

        boolean hasHeaders = (null != headers && headers.length > 0);

        if (hasHeaders) {
            final String headerTokens = " \n\r";

            for (int headerIndex = headers.length > getRemoteReceivedHeaderIndex() ? getRemoteReceivedHeaderIndex() : headers.length - 1; headerIndex >= 0 && domainBuffer.length() == 0; headerIndex--) {
                StringTokenizer tokenizer = new StringTokenizer(headers[headerIndex], headerTokens);
                boolean inFrom = false;
                while (!inFrom && tokenizer.hasMoreTokens()) {
                    inFrom = tokenizer.nextToken().equals("from");
                }
                while (inFrom && tokenizer.hasMoreTokens()) {
                    String token = tokenizer.nextToken();
                    inFrom = (!getRFC2822RECEIVEDHeaderFields().contains(token));
                    if (inFrom) {
                        domainBuffer.append(token);
                        domainBuffer.append(' ');
                    }
                }
            }
        }
        if (domainBuffer.length() == 0) {
            try {
                domainBuffer.append(getDNSServer().getLocalHost().getCanonicalHostName());
            } catch (UnknownHostException ue) {
                domainBuffer.append("[127.0.0.1]");
            }
        }
        return domainBuffer.toString().trim();
    }

    protected void handleBouncing(Mail mail) throws MessagingException {
        mail.setState(Mail.ERROR);
        setMessageDeleted();

        mail.setErrorMessage("This mail from FetchMail task " + getFetchTaskName() + " seems to be bouncing!");
        logStatusError("Message is bouncing! Deleted from message store and moved to the Error repository.");
    }

    protected void handleParseException(ParseException ex) throws MessagingException {
        if (!isLeaveUndeliverable()) {
            setMessageDeleted();
        }
        if (isMarkUndeliverableSeen()) {
            setMessageSeen();
        }
        logStatusWarn("Message could not be delivered due to an error parsing a mail address.");
        LOGGER.debug("UNDELIVERABLE Message ID: {}", getMessageIn().getMessageID(), ex);
    }

    protected void handleUnknownHostException(UnknownHostException ex) throws MessagingException {
        if (!isLeaveUndeliverable()) {
            setMessageDeleted();
        }

        if (isMarkUndeliverableSeen()) {
            setMessageSeen();
        }

        logStatusWarn("Message could not be delivered due to an error determining the remote domain.");
        LOGGER.debug("UNDELIVERABLE Message ID: {}", getMessageIn().getMessageID(), ex);
    }

    protected boolean isLocalRecipient(MailAddress recipient) throws UsersRepositoryException {
        return isLocalServer(recipient)
            && getLocalUsers().contains(getLocalUsers().getUsername(recipient));
    }

    protected boolean isLocalServer(MailAddress recipient) {
        try {
            return getConfiguration().getDomainList().containsDomain(recipient.getDomain());
        } catch (DomainListException e) {
            LOGGER.error("Unable to access DomainList", e);
            return false;
        }
    }

    protected boolean isBlacklistedRecipient(MailAddress recipient) {
        return getBlacklist().contains(recipient);
    }

    protected boolean isBouncing() throws MessagingException {
        Enumeration<String> enumeration = getMessageIn().getMatchingHeaderLines(new String[]{"X-fetched-from"});
        int count = 0;
        while (enumeration.hasMoreElements()) {
            String header = enumeration.nextElement();
            if (header.equals(getFetchTaskName())) {
                count++;
            }
        }
        return count >= 3;
    }

    protected void sendMail(Mail mail) throws MessagingException {
        getMailQueue().enQueue(mail);

        if (!isLeave()) {
            setMessageDeleted();
        }

        if (isMarkSeen()) {
            setMessageSeen();
        }

        StringBuilder messageBuffer = new StringBuilder("Spooled message to recipients: ");
        for (MailAddress address : mail.getRecipients()) {
            messageBuffer.append(address);
            messageBuffer.append(' ');
        }
        messageBuffer.append('.');
        logStatusInfo(messageBuffer.toString());
    }


    protected String getEnvelopeRecipient(MimeMessage msg) throws MessagingException {
        String res = getCustomRecipientHeader();
        if (res != null && res.length() > 0) {
            String[] headers = msg.getHeader(getCustomRecipientHeader());
            if (headers != null) {
                String mailFor = headers[0];
                if (mailFor.startsWith("<") && mailFor.endsWith(">")) {
                    mailFor = mailFor.substring(1, (mailFor.length() - 1));
                }
                return mailFor;
            }
        } else {
            try {
                Enumeration<String> enumeration = msg.getMatchingHeaderLines(new String[]{"Received"});
                while (enumeration.hasMoreElements()) {
                    String received = enumeration.nextElement();

                    int nextSearchAt = 0;
                    int i = 0;
                    int start = 0;
                    int end = 0;
                    boolean usableAddress = false;
                    while (!usableAddress && (i != -1)) {
                        i = received.indexOf("for ", nextSearchAt);
                        if (i > 0) {
                            start = i + 4;
                            end = 0;
                            nextSearchAt = start;
                            for (int c = start; c < received.length(); c++) {
                                char ch = received.charAt(c);
                                switch (ch) {
                                    case '<':
                                        continue;
                                    case '@':
                                        usableAddress = true;
                                        continue;
                                    case ' ':
                                        end = c;
                                        break;
                                    case ';':
                                        end = c;
                                        break;
                                }
                                if (end > 0) {
                                    break;
                                }
                            }
                        }
                    }
                    if (usableAddress) {
                        String mailFor = received.substring(start, end);

                        if (mailFor.startsWith("<") && mailFor.endsWith(">")) {
                            mailFor = mailFor.substring(1, (mailFor.length() - 1));
                        }

                        return mailFor;
                    }
                }
            } catch (MessagingException me) {
                logStatusWarn("No Received headers found.");
            }
        }
        return null;
    }

    protected MailAddress getIntendedRecipient() throws MessagingException {
        if (isIgnoreRecipientHeader()) {
            StringBuilder messageBuffer = new StringBuilder("Ignoring recipient header. Using configured recipient as new envelope recipient: ");
            messageBuffer.append(getRecipient());
            messageBuffer.append('.');
            logStatusInfo(messageBuffer.toString());
            return getRecipient();
        }

        String targetRecipient = getEnvelopeRecipient(getMessageIn());
        if (targetRecipient != null) {
            MailAddress recipient = new MailAddress(targetRecipient);
            StringBuilder messageBuffer = new StringBuilder("Using original envelope recipient as new envelope recipient: ");
            messageBuffer.append(recipient);
            messageBuffer.append('.');
            logStatusInfo(messageBuffer.toString());
            return recipient;
        }

        Address[] allRecipients = getMessageIn().getAllRecipients();
        if (allRecipients.length == 1) {
            MailAddress recipient = new MailAddress((InternetAddress) allRecipients[0]);
            StringBuilder messageBuffer = new StringBuilder("Using sole recipient header address as new envelope recipient: ");
            messageBuffer.append(recipient);
            messageBuffer.append('.');
            logStatusInfo(messageBuffer.toString());
            return recipient;
        }

        return null;
    }

    protected MimeMessage getMessageIn() {
        return fieldMessageIn;
    }

    protected void setMessageIn(MimeMessage messageIn) {
        fieldMessageIn = messageIn;
    }

    protected boolean isRemoteRecipient() {
        return fieldRemoteRecipient;
    }

    protected boolean isPreviouslyUnprocessed() {
        return true;
    }

    protected void logStatusInfo(String detailMsg) throws MessagingException {
        LOGGER.info("{}", getStatusReport(detailMsg));
    }

    protected void logStatusWarn(String detailMsg) throws MessagingException {
        LOGGER.warn("{}", getStatusReport(detailMsg));
    }

    protected void logStatusError(String detailMsg) throws MessagingException {
        LOGGER.error("{}", getStatusReport(detailMsg));
    }

    protected StringBuilder getStatusReport(String detailMsg) throws MessagingException {
        StringBuilder messageBuffer = new StringBuilder(detailMsg);
        if (detailMsg.length() > 0) {
            messageBuffer.append(' ');
        }
        messageBuffer.append("Message ID: ");
        messageBuffer.append(getMessageIn().getMessageID());
        messageBuffer.append(". Flags: Seen = ");
        messageBuffer.append(Boolean.valueOf(isMessageSeen()));
        messageBuffer.append(", Delete = ");
        messageBuffer.append(Boolean.valueOf(isMessageDeleted()));
        messageBuffer.append('.');
        return messageBuffer;
    }

    protected boolean isUserUndefined() {
        return fieldUserUndefined;
    }

    protected boolean isMessageDeleted() throws MessagingException {
        return getMessageIn().isSet(Flags.Flag.DELETED);
    }

    protected boolean isMessageSeen() throws MessagingException {
        return getMessageIn().isSet(Flags.Flag.SEEN);
    }

    protected void setMessageDeleted() throws MessagingException {
        getMessageIn().setFlag(Flags.Flag.DELETED, true);
    }

    protected void setMessageSeen() throws MessagingException {
        if (!getMessageIn().getFolder().getPermanentFlags().contains(Flags.Flag.SEEN)) {
            handleMarkSeenNotPermanent();
        } else {
            getMessageIn().setFlag(Flags.Flag.SEEN, true);
        }
    }

    protected void handleMarkSeenNotPermanent() throws MessagingException {
        getMessageIn().setFlag(Flags.Flag.SEEN, true);
        logStatusWarn("Message marked as SEEN, but the folder does not support a permanent SEEN flag.");
    }

    protected boolean isBlacklistedRecipient() {
        return fieldBlacklistedRecipient;
    }

    protected void setRemoteRecipient(boolean localRecipient) {
        fieldRemoteRecipient = localRecipient;
    }

    protected void setUserUndefined(boolean userUndefined) {
        fieldUserUndefined = userUndefined;
    }

    protected void addMailAttributes(Mail aMail) throws MessagingException {
        aMail.setAttribute(new Attribute(makeAttributeName("taskName"), AttributeValue.of(getFetchTaskName())));

        aMail.setAttribute(new Attribute(makeAttributeName("folderName"), AttributeValue.of(getMessageIn().getFolder().getFullName())));

        if (isRemoteRecipient()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isRemoteRecipient"), AttributeValue.of(true)));
        }

        if (isUserUndefined()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isUserUndefined"), AttributeValue.of(true)));
        }

        if (isBlacklistedRecipient()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isBlacklistedRecipient"), AttributeValue.of(true)));
        }

        if (isRecipientNotFound()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isRecipientNotFound"), AttributeValue.of(true)));
        }

        if (isMaxMessageSizeExceeded()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isMaxMessageSizeExceeded"), AttributeValue.of(Integer.toString(getMessageIn().getSize()))));
        }

        if (isRemoteReceivedHeaderInvalid()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isRemoteReceivedHeaderInvalid"), AttributeValue.of(true)));
        }

        if (isDefaultSenderLocalPart()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isDefaultSenderLocalPart"), AttributeValue.of(true)));
        }

        if (isDefaultSenderDomainPart()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isDefaultSenderDomainPart"), AttributeValue.of(true)));
        }

        if (isDefaultRemoteAddress()) {
            aMail.setAttribute(new Attribute(makeAttributeName("isDefaultRemoteAddress"), AttributeValue.of(true)));
        }
    }

    protected void addErrorMessages(Mail mail) throws MessagingException {
        if (isMaxMessageSizeExceeded()) {
            StringBuilder msgBuffer = new StringBuilder("550 - Rejected - This message has been rejected as the message size of ");
            msgBuffer.append(getMessageIn().getSize() * 1000 / 1024 / 1000f);
            msgBuffer.append("KB exceeds the maximum permitted size of ");
            msgBuffer.append(getMaxMessageSizeLimit() / 1024);
            msgBuffer.append("KB.");
            mail.setErrorMessage(msgBuffer.toString());
        }
    }

    protected void setBlacklistedRecipient(boolean blacklisted) {
        fieldBlacklistedRecipient = blacklisted;
    }

    protected boolean isRecipientNotFound() {
        return fieldRecipientNotFound;
    }

    protected void setRecipientNotFound(boolean recipientNotFound) {
        fieldRecipientNotFound = recipientNotFound;
    }

    protected String getRemoteDomain() throws MessagingException {
        String remoteDomain;
        if (null == (remoteDomain = getRemoteDomainBasic())) {
            updateRemoteDomain();
            return getRemoteDomain();
        }
        return remoteDomain;
    }

    private String getRemoteDomainBasic() {
        return fieldRemoteDomain;
    }

    protected void setRemoteDomain(String remoteDomain) {
        fieldRemoteDomain = remoteDomain;
    }

    protected void updateRemoteDomain() throws MessagingException {
        setRemoteDomain(computeRemoteDomain());
    }

    protected String computeRemoteAddress() throws MessagingException, UnknownHostException {
        String domain = getRemoteDomain();
        String address;
        String validatedAddress;
        int ipAddressStart = domain.indexOf('[');
        int ipAddressEnd = -1;

        if (ipAddressStart > -1) {
            ipAddressEnd = domain.indexOf(']', ipAddressStart);
        } else {
            ipAddressStart = domain.indexOf('(');
            if (ipAddressStart > -1) {
                ipAddressEnd = domain.indexOf(')', ipAddressStart);
            }
        }
        if (ipAddressEnd > -1) {
            address = domain.substring(ipAddressStart + 1, ipAddressEnd);
        } else {
            int hostNameEnd = domain.indexOf(' ');
            if (hostNameEnd == -1) {
                hostNameEnd = domain.length();
            }
            address = domain.substring(0, hostNameEnd);
        }
        validatedAddress = getDNSServer().getByName(address).getHostAddress();

        return validatedAddress;
    }

    protected String computeRemoteHostName() throws MessagingException, UnknownHostException {
        return getDNSServer().getHostName(getDNSServer().getByName(getRemoteAddress()));
    }

    protected String getRemoteAddress() throws MessagingException, UnknownHostException {
        String remoteAddress;
        if (null == (remoteAddress = getRemoteAddressBasic())) {
            updateRemoteAddress();
            return getRemoteAddress();
        }
        return remoteAddress;
    }

    private String getRemoteAddressBasic() {
        return fieldRemoteAddress;
    }

    protected String getRemoteHostName() throws MessagingException, UnknownHostException {
        String remoteHostName;
        if (null == (remoteHostName = getRemoteHostNameBasic())) {
            updateRemoteHostName();
            return getRemoteHostName();
        }
        return remoteHostName;
    }

    private String getRemoteHostNameBasic() {
        return fieldRemoteHostName;
    }

    protected void setRemoteAddress(String remoteAddress) {
        fieldRemoteAddress = remoteAddress;
    }

    protected void updateRemoteAddress() throws MessagingException, UnknownHostException {
        setRemoteAddress(computeRemoteAddress());
    }

    protected void setRemoteHostName(String remoteHostName) {
        fieldRemoteHostName = remoteHostName;
    }

    protected void updateRemoteHostName() throws MessagingException, UnknownHostException {
        setRemoteHostName(computeRemoteHostName());
    }

    public static String getRFC2822RECEIVEDHeaderFields() {
        return fieldRFC2822RECEIVEDHeaderFields;
    }

    protected Boolean isMaxMessageSizeExceeded() throws MessagingException {
        Boolean isMaxMessageSizeExceeded;
        if (null == (isMaxMessageSizeExceeded = isMaxMessageSizeExceededBasic())) {
            updateMaxMessageSizeExceeded();
            return isMaxMessageSizeExceeded();
        }
        return isMaxMessageSizeExceeded;
    }

    protected void updateMaxMessageSizeExceeded() throws MessagingException {
        setMaxMessageSizeExceeded(computeMaxMessageSizeExceeded());
    }

    protected Boolean computeMaxMessageSizeExceeded() throws MessagingException {
        if (0 == getMaxMessageSizeLimit()) {
            return Boolean.FALSE;
        }
        return getMessageIn().getSize() > getMaxMessageSizeLimit();
    }

    private Boolean isMaxMessageSizeExceededBasic() {
        return fieldMaxMessageSizeExceeded;
    }

    protected void setMaxMessageSizeExceeded(Boolean maxMessageSizeExceeded) {
        fieldMaxMessageSizeExceeded = maxMessageSizeExceeded;
    }

    protected Boolean isRemoteReceivedHeaderInvalid() throws MessagingException {
        Boolean isInvalid;
        if (null == (isInvalid = isRemoteReceivedHeaderInvalidBasic())) {
            updateRemoteReceivedHeaderInvalid();
            return isRemoteReceivedHeaderInvalid();
        }
        return isInvalid;
    }

    protected Boolean computeRemoteReceivedHeaderInvalid() throws MessagingException {
        Boolean isInvalid = Boolean.FALSE;
        try {
            getRemoteAddress();
        } catch (UnknownHostException e) {
            isInvalid = Boolean.TRUE;
        }
        return isInvalid;
    }

    private Boolean isRemoteReceivedHeaderInvalidBasic() {
        return fieldRemoteReceivedHeaderInvalid;
    }

    protected void setRemoteReceivedHeaderInvalid(Boolean remoteReceivedHeaderInvalid) {
        fieldRemoteReceivedHeaderInvalid = remoteReceivedHeaderInvalid;
    }

    protected void updateRemoteReceivedHeaderInvalid() throws MessagingException {
        setRemoteReceivedHeaderInvalid(computeRemoteReceivedHeaderInvalid());
    }

    protected boolean isDefaultSenderDomainPart() {
        return fieldDefaultSenderDomainPart;
    }

    protected boolean isDefaultSenderLocalPart() {
        return fieldDefaultSenderLocalPart;
    }

    protected void setDefaultSenderDomainPart(boolean defaultSenderDomainPart) {
        fieldDefaultSenderDomainPart = defaultSenderDomainPart;
    }

    protected void setDefaultSenderLocalPart(boolean defaultSenderLocalPart) {
        fieldDefaultSenderLocalPart = defaultSenderLocalPart;
    }

    protected boolean isDefaultRemoteAddress() {
        return fieldDefaultRemoteAddress;
    }

    protected void setDefaultRemoteAddress(boolean defaultRemoteAddress) {
        fieldDefaultRemoteAddress = defaultRemoteAddress;
    }

    private AttributeName makeAttributeName(String suffix) {
        return AttributeName.of(getAttributePrefix() + suffix);
    }
}
