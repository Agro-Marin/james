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

package org.apache.james.transport.mailets.redirect;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;

import org.apache.james.core.MailAddress;
import org.apache.james.dnsservice.api.DNSService;
import org.apache.james.transport.mailets.Redirect;
import org.apache.mailet.Mail;
import org.apache.mailet.Mailet;
import org.apache.mailet.MailetConfig;

import com.google.common.collect.ImmutableList;


public interface RedirectNotify extends Mailet, MailetConfig {

    List<String> REVERSE_PATH_ALLOWED_SPECIALS = ImmutableList.of("postmaster", "sender", "null", "unaltered");
    List<String> SENDER_ALLOWED_SPECIALS = ImmutableList.of("postmaster", "sender", "unaltered");

    InitParameters getInitParameters();

    Set<String> getAllowedInitParameters();

    DNSService getDNSService();

    @Deprecated
    void log(String message);
    
    @Deprecated
    void log(String message, Throwable t);

    String getMessage(Mail originalMail) throws MessagingException;

    List<MailAddress> getRecipients() throws MessagingException; 

    List<MailAddress> getRecipients(Mail originalMail) throws MessagingException; 

    List<InternetAddress> getTo() throws MessagingException;

    List<MailAddress> getTo(Mail originalMail) throws MessagingException;

    Optional<MailAddress> getReplyTo() throws MessagingException;

    Optional<MailAddress> getReplyTo(Mail originalMail) throws MessagingException;

    Optional<MailAddress> getReversePath() throws MessagingException; 

    Optional<MailAddress> getReversePath(Mail originalMail) throws MessagingException;

    Optional<MailAddress> getSender() throws MessagingException; 

    Optional<MailAddress> getSender(Mail originalMail) throws MessagingException;

    Optional<String> getSubjectPrefix(Mail newMail, String subjectPrefix, Mail originalMail) throws MessagingException;

    @Override
    void service(Mail originalMail) throws MessagingException;
}
