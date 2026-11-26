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



package org.apache.james.transport.mailets;

import java.io.IOException;
import java.security.cert.CertificateEncodingException;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import org.apache.james.filesystem.api.FileSystem;
import org.apache.james.transport.KeyStoreHolder;
import org.apache.james.transport.KeyStoreHolderConfiguration;
import org.apache.james.transport.KeyStoreHolderFactory;
import org.apache.james.transport.SMIMESignerInfo;
import org.apache.mailet.Attribute;
import org.apache.mailet.AttributeName;
import org.apache.mailet.AttributeValue;
import org.apache.mailet.Mail;
import org.apache.mailet.MailetConfig;
import org.apache.mailet.base.GenericMailet;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.mail.smime.SMIMEException;
import org.bouncycastle.mail.smime.SMIMESigned;
import org.eclipse.angus.mail.util.BASE64DecoderStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SMIMECheckSignature extends GenericMailet {
    private static final Logger LOGGER = LoggerFactory.getLogger(SMIMECheckSignature.class);

    private static final String SMIME_STATUS_HEADER = "X-SMIME-Status";

    private final FileSystem fileSystem;
    private KeyStoreHolder trustedCertificateStore;
    private boolean stripSignature = false;
    private boolean onlyTrusted = true;
    private AttributeName mailAttribute = AttributeName.of("org.apache.james.SMIMECheckSignature");

    @Inject
    public SMIMECheckSignature(FileSystem fileSystem) {
        this.fileSystem = fileSystem;
    }

    @Override
    public void init() throws MessagingException {
        MailetConfig config = getMailetConfig();

        String stripSignatureConf = config.getInitParameter("strip");
        if (stripSignatureConf != null) {
            stripSignature = Boolean.parseBoolean(stripSignatureConf);
        }
        
        String onlyTrustedConf = config.getInitParameter("onlyTrusted");
        if (onlyTrustedConf != null) {
            onlyTrusted = Boolean.parseBoolean(onlyTrustedConf);
        }
        
        String mailAttributeConf = config.getInitParameter("mailAttribute");
        if (mailAttributeConf != null) {
            mailAttribute = AttributeName.of(mailAttributeConf);
        }

        trustedCertificateStore = KeyStoreHolderFactory.from(fileSystem).createKeyStoreHolder(KeyStoreHolderConfiguration.from(config));
    }

    @Override
    public void service(Mail mail) throws MessagingException {
        MimeMessage message = mail.getMessage();

        MimeBodyPart strippedMessage = null;
        
        List<SMIMESignerInfo> signers = null;

        boolean isMessageSigned = false;
        boolean isSignatureGood = false;
        
        try {
            SMIMESigned signed = asSMIMESigned(message);

            if (signed != null) {
                signers = trustedCertificateStore.verifySignatures(signed);
                strippedMessage = signed.getContent();
                isMessageSigned = true;
            } else {
                LOGGER.info("Content not identified as signed");
            }
            
        } catch (CMSException | SMIMEException e) {
            LOGGER.warn("Error during the analysis of the signed message", e);
            signers = null;
        } catch (IOException e) {
            LOGGER.warn("IO error during the analysis of the signed message", e);
            signers = null;
        } catch (Exception e) {
            LOGGER.warn("Generic error occurred during the analysis of the message", e);
            signers = null;
        }
        
        if (signers != null) {
            ArrayList<AttributeValue<?>> signerinfolist = signerInfoList(signers);

            if (!signerinfolist.isEmpty()) {
                mail.setAttribute(new Attribute(mailAttribute, AttributeValue.of(signerinfolist)));
                isSignatureGood = true;
            } else {
                strippedMessage = null;
            }
        }

        setSMIMEStatus(mail, isMessageSigned, isSignatureGood);

        if (stripSignature && strippedMessage != null) {
            stripSignature(mail, message, strippedMessage);
        }
    }

    private void setSMIMEStatus(Mail mail, boolean isMessageSigned, boolean isSignatureGood) throws MessagingException {
        if (!isMessageSigned) {
            mail.getMessage().setHeader(SMIME_STATUS_HEADER, "Not signed");
        } else if (isSignatureGood) {
            mail.getMessage().setHeader(SMIME_STATUS_HEADER, "Good signature");
        } else {
            mail.getMessage().setHeader(SMIME_STATUS_HEADER, "Bad signature");
        }
    }

    private ArrayList<AttributeValue<?>> signerInfoList(List<SMIMESignerInfo> signers) {
        ArrayList<AttributeValue<?>> signerinfolist = new ArrayList<>();

        for (SMIMESignerInfo info : signers) {
            if (info.isSignValid()
                    && (!onlyTrusted || info.getCertPath() != null)) {
                try {
                    signerinfolist.add(AttributeValue.of(info.getSignerCertificate().getEncoded()));
                } catch (CertificateEncodingException e) {
                    LOGGER.warn("Failed to encode certificate", e);
                }
            }
        }
        return signerinfolist;
    }

    private void stripSignature(Mail mail, MimeMessage message, MimeBodyPart strippedMessage) throws MessagingException {
        try {
            Object obj = strippedMessage.getContent();
            if (obj instanceof Multipart) {
                message.setContent((Multipart) obj);
            } else {
                message.setContent(obj, strippedMessage.getContentType());
            }
            message.saveChanges();
            mail.setMessage(message);
        } catch (Exception e) {
            throw new MessagingException("Error during the extraction of the signed content from the message.", e);
        }
    }

    private SMIMESigned asSMIMESigned(MimeMessage message) throws IOException, MessagingException, CMSException, SMIMEException {
        Object obj = message.getContent();
        SMIMESigned signed;
        if (obj instanceof MimeMultipart) {
            signed = new SMIMESigned((MimeMultipart) message.getContent());
        } else if (obj instanceof SMIMESigned) {
            signed = (SMIMESigned) obj;
        } else if (obj instanceof byte[] || obj instanceof BASE64DecoderStream) {
            signed = new SMIMESigned(message);
        } else {
            signed = null;
        }
        return signed;
    }
}
