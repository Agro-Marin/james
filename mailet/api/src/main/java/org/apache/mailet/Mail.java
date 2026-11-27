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


package org.apache.mailet;

import java.io.Serializable;
import java.util.Collection;
import java.util.Date;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.james.core.MailAddress;
import org.apache.james.core.MaybeSender;
import org.apache.james.core.Username;
import org.apache.mailet.PerRecipientHeaders.Header;

import com.google.common.collect.ImmutableMap;

public interface Mail extends Serializable, Cloneable {
    String GHOST = "ghost";
    String DEFAULT = "root";
    String ERROR = "error";
    String TRANSPORT = "transport";
    String LOCAL_DELIVERY = "local-delivery";

    AttributeName SMTP_AUTH_USER = AttributeName.of("org.apache.james.SMTPAuthUser");
    AttributeName JMAP_AUTH_USER = AttributeName.of("org.apache.james.jmap.send.MailMetaData.username");
    AttributeName SMTP_HELO = AttributeName.of("org.apache.james.HELO");
    AttributeName SSL_PROTOCOL = AttributeName.of("org.apache.james.ssl.protocol");
    AttributeName SSL_CIPHER = AttributeName.of("org.apache.james.ssl.cipher");
    AttributeName SMTP_SESSION_ID = AttributeName.of("org.apache.james.SMTPSessionID");
    AttributeName MAILET_ERROR = AttributeName.of("org.apache.james.MailetError");
    Attribute SENT_BY_MAILET_ATTRIBUTE = Attribute.convertToAttribute("org.apache.james.SentByMailet", true);

    @Deprecated
    String SMTP_AUTH_USER_ATTRIBUTE_NAME = SMTP_AUTH_USER.asString();

    @Deprecated
    String MAILET_ERROR_ATTRIBUTE_NAME = MAILET_ERROR.asString();

    @Deprecated
    String SENT_BY_MAILET = SENT_BY_MAILET_ATTRIBUTE.getName().asString();

    String getName();
    
    void setName(String newName);
    
    MimeMessage getMessage() throws MessagingException;
    
    Collection<MailAddress> getRecipients();

    void setRecipients(Collection<MailAddress> recipients);
    
    /**
     * Returns the sender of the message, as specified by the SMTP "MAIL FROM" command,
     * or internally defined.
     *
     * Note that SMTP null sender ( "&lt;&gt;" ) needs to be implicitly handled by the caller
     * in the form of 'null' or {@link MailAddress#nullSender()}.
     * Replacement method adds type safety on this operation.
     *
     * @return the sender of this message
     * @deprecated see {@link #getMaybeSender()}
     */
    @Deprecated
    MailAddress getSender();

    default MaybeSender getMaybeSender() {
        return MaybeSender.of(getSender());
    }

    default boolean hasSender() {
        return !getMaybeSender().isNullSender();
    }

    Mail duplicate() throws MessagingException;
    
    String getState();
    
    String getRemoteHost();
    
    String getRemoteAddr();
    
    String getErrorMessage();
    
    void setErrorMessage(String msg);
    
    void setMessage(MimeMessage message) throws MessagingException;
    
    void setState(String state);

    Stream<Attribute> attributes();

    /**
     * Returns the value of the named Mail instance attribute,
     * or null if the attribute does not exist.
     *
     * @param name the attribute name
     * @return the attribute value, or null if the attribute does not exist
     * @since Mailet API v2.1
     * @deprecated see {@link #getAttribute(AttributeName)}
     */
    @Deprecated
    Serializable getAttribute(String name);

    Optional<Attribute> getAttribute(AttributeName name);

    /**
     * Returns an Iterator over the names of all attributes which are set
     * in this Mail instance.
     * <p>
     * The {@link #getAttribute} method can be called to
     * retrieve an attribute's value given its name.
     *
     * @return an Iterator (of Strings) over all attribute names
     * @since Mailet API v2.1
     * @deprecated see {@link #attributeNames()}
     */
    @Deprecated
    Iterator<String> getAttributeNames();

    Stream<AttributeName> attributeNames();

    boolean hasAttributes();
    
    /**
     * Removes the attribute with the given name from this Mail instance.
     * 
     * @param name the name of the attribute to be removed
     * @return the value of the removed attribute, or null
     *      if there was no such attribute (or if the attribute existed
     *      and its value was null)
     * @since Mailet API v2.1
     * @deprecated see {@link #removeAttribute(AttributeName)
     */
    @Deprecated
    Serializable removeAttribute(String name);

    Optional<Attribute> removeAttribute(AttributeName attributeName);
    
    void removeAllAttributes();
    
    /**
     * Associates an attribute with the given name and value with this Mail instance.
     * If an attribute with the given name already exists, it is replaced, and the
     * previous value is returned.
     * <p>
     * Conventionally, attribute names should follow the namespacing guidelines
     * for Java packages.
     * The Mailet API specification reserves names matching
     * <i>org.apache.james.*</i> and <i>org.apache.mailet.*</i>.
     *
     * @param name the attribute name
     * @param object the attribute value
     * @return the value of the previously existing attribute with the same name,
     *      or null if there was no such attribute (or if the attribute existed
     *      and its value was null)
     * @since Mailet API v2.1
     * @deprecated see {@link #setAttribute(Attribute)
     */
    @Deprecated
    Serializable setAttribute(String name, Serializable object);

    Optional<Attribute> setAttribute(Attribute attribute);

    void addSpecificHeaderForRecipient(Header header, MailAddress recipient);

    PerRecipientHeaders getPerRecipientSpecificHeaders();

    long getMessageSize() throws MessagingException;

    Date getLastUpdated();
    
    void setLastUpdated(Date lastUpdated);

    default Map<AttributeName, Attribute> attributesMap() {
        return attributeNames()
            .map(name -> getAttribute(name).map(attribute -> Pair.of(name, attribute)))
            .flatMap(Optional::stream)
            .collect(ImmutableMap.toImmutableMap(Pair::getKey, Pair::getValue));
    }

    default Optional<DsnParameters> dsnParameters() {
        return DsnParameters.fromAttributeValue(DsnParameters.DsnAttributeValues.extract(attributesMap()));
    }

    default void setDsnParameters(DsnParameters dsnParameters) {
        DsnParameters.DsnAttributeValues.forEachDsnAttributeName(this::removeAttribute);
        dsnParameters.toAttributes()
            .asAttributes()
            .forEach(this::setAttribute);
    }

    default Optional<Username> loggedInUser() {
        return getAttribute(Mail.SMTP_AUTH_USER)
            .or(() -> getAttribute(Mail.JMAP_AUTH_USER))
            .map(attribute -> attribute.getValue().value())
            .filter(String.class::isInstance)
            .map(String.class::cast)
            .map(Username::of);
    }
}
