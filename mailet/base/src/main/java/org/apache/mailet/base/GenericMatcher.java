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


package org.apache.mailet.base;

import java.util.Collection;

import jakarta.mail.MessagingException;

import org.apache.james.core.MailAddress;
import org.apache.mailet.Mail;
import org.apache.mailet.MailetContext;
import org.apache.mailet.Matcher;
import org.apache.mailet.MatcherConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class GenericMatcher implements Matcher, MatcherConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(GenericMatcher.class);
    private MatcherConfig config = null;

    @Override
    public void destroy() {
    }

    @Override
    public String getCondition() {
        return config.getCondition();
    }

    @Override
    public MatcherConfig getMatcherConfig() {
        return config;
    }

    @Override
    public MailetContext getMailetContext() {
        return getMatcherConfig().getMailetContext();
    }

    /**
     * Returns information about the matcher, such as author, version, and
     * copyright.  By default, this method returns an empty string. Override
     * this method to have it return a meaningful value.
     *
     * @return String information about this matcher, by default an empty string
     */
    @Override
    public String getMatcherInfo() {
        return "";
    }

    @Override
    public String getMatcherName() {
        return config.getMatcherName();
    }


    @Override
    public void init(MatcherConfig newConfig) throws MessagingException {
        config = newConfig;
        init();
    }

    public void init() throws MessagingException {
    }

    /**
     * Writes the specified message to a matcher log file.
     *
     * @param message - a String specifying the message to be written to the log file
     * @deprecated Prefer using SLF4J LoggingFactory to get a Logger in each class
     */
    @Deprecated
    public void log(String message) {
        LOGGER.info(message);
    }

    /**
     * Writes an explanatory message and a stack trace for a given Throwable
     * exception to the matcher log file.
     *
     * @param message - a String that describes the error or exception
     * @param t - the java.lang.Throwable error or exception
     * @deprecated Prefer using SLF4J LoggingFactory to get a Logger in each class
     */
    @Deprecated
    public void log(String message, Throwable t) {
        LOGGER.error(message, t);
    }

    @Override
    public abstract Collection<MailAddress> match(Mail mail) throws MessagingException;
}
