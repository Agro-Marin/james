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
package org.apache.james.imap.message.response;

import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.mail.Flags;

import org.apache.james.imap.api.message.response.ImapResponseMessage;
import org.apache.james.imap.message.Literal;
import org.apache.james.mailbox.MessageSequenceNumber;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.ModSeq;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.ThreadId;

public final class FetchResponse implements ImapResponseMessage {
    private final MessageSequenceNumber messageNumber;
    private final Flags flags;
    private final MessageUid uid;
    private final Date internalDate;
    private final Optional<Date> saveDate;
    private final Long size;
    private final List<BodyElement> elements;
    private final Envelope envelope;
    private final Structure body;
    private final Structure bodystructure;
    private final ModSeq modSeq;
    private final MessageId emailId;
    private final ThreadId threadId;

    public FetchResponse(MessageSequenceNumber messageNumber, Flags flags, MessageUid uid, Optional<Date> saveDate, ModSeq modSeq, Date internalDate, Long size, Envelope envelope, Structure body, Structure bodystructure, List<BodyElement> elements, MessageId emailId, ThreadId threadId) {
        this.messageNumber = messageNumber;
        this.flags = flags;
        this.uid = uid;
        this.internalDate = internalDate;
        this.saveDate = saveDate;
        this.size = size;
        this.envelope = envelope;
        this.elements = elements;
        this.body = body;
        this.bodystructure = bodystructure;
        this.modSeq = modSeq;
        this.emailId = emailId;
        this.threadId = threadId;
    }

    public Structure getBody() {
        return body;
    }

    public Structure getBodyStructure() {
        return bodystructure;
    }

    public MessageSequenceNumber getMessageNumber() {
        return messageNumber;
    }

    public Flags getFlags() {
        return flags;
    }

    public MessageUid getUid() {
        return uid;
    }

    public Date getInternalDate() {
        return internalDate;
    }

    public Long getSize() {
        return size;
    }

    public Envelope getEnvelope() {
        return envelope;
    }

    public List<BodyElement> getElements() {
        return elements;
    }
    
    public ModSeq getModSeq() {
        return modSeq;
    }

    public MessageId getEmailId() {
        return emailId;
    }

    public ThreadId getThreadId() {
        return threadId;
    }

    public Optional<Date> getSaveDate() {
        return saveDate;
    }

    public interface Structure {
        String getMediaType();

        String getSubType();

        List<String> getParameters();

        String getId();

        String getDescription();

        String getEncoding();

        long getOctets();

        long getLines();

        String getMD5();

        Map<String, String> getDispositionParams();

        String getDisposition();

        List<String> getLanguages();

        String getLocation();

        Iterator<Structure> parts();

        Envelope getEnvelope();

        Structure getBody();
    }

    public interface BodyElement extends Literal {

        String getName();

    }

    public interface Envelope {

        String getDate();

        String getSubject();

        Address[] getFrom();

        Address[] getSender();

        Address[] getReplyTo();

        Address[] getTo();

        Address[] getCc();

        Address[] getBcc();

        String getInReplyTo();

        String getMessageId();

        interface Address {

            String getPersonalName();

            String getAtDomainList();

            String getMailboxName();

            String getHostName();
        }
    }
}
