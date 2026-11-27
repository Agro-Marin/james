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

import static java.util.function.Predicate.not;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.mail.MessagingException;

import org.apache.commons.lang3.StringUtils;
import org.apache.mailet.Mail;
import org.apache.mailet.Mailet;
import org.apache.mailet.MailetConfig;
import org.apache.mailet.MailetContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Streams;

public abstract class GenericMailet implements Mailet, MailetConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(GenericMailet.class);

    private static final String YES = "yes";
    private static final String NO = "no";
    private static final String TRUE = "true";
    private static final String FALSE = "false";
    private static final String CONFIG_IS_NULL_ERROR_MESSAGE = "Mailet configuration must be set before getInitParameter is called.";
    private static final List<String> ERROR_PARAMETERS = ImmutableList.of("onMailetException", "onMatchException");

    private MailetConfig config = null;

    public GenericMailet(MailetConfig config) {
        this.config = config;
    }

    public GenericMailet() {
    }

    public boolean getInitParameter(String name, boolean defaultValue) {
        Preconditions.checkState(config != null, CONFIG_IS_NULL_ERROR_MESSAGE);
        return MailetUtil.getInitParameter(config, name).orElse(defaultValue);
    }

    public Optional<String> getInitParameterAsOptional(String name) {
        String value = getInitParameter(name);
        if (Strings.isNullOrEmpty(value)) {
            return Optional.empty();
        }
        return Optional.of(value);
    }

    public boolean getBooleanParameter(String value, boolean defaultValue) {
        if (defaultValue) {
            return !isFalseOrNo(value);
        }
        return isTrueOrYes(value);
    }

    private static boolean isFalseOrNo(String value) {
        return StringUtils.containsIgnoreCase(value, FALSE) || StringUtils.containsIgnoreCase(value, NO);
    }

    private static boolean isTrueOrYes(String value) {
        return StringUtils.containsIgnoreCase(value, TRUE) || StringUtils.containsIgnoreCase(value, YES);
    }

    @Override
    public String getInitParameter(String name) {
        Preconditions.checkState(config != null, CONFIG_IS_NULL_ERROR_MESSAGE);
        return config.getInitParameter(name);
    }

    public String getInitParameter(String name, String defValue) {
        Preconditions.checkState(config != null, CONFIG_IS_NULL_ERROR_MESSAGE);
        String res = config.getInitParameter(name);
        if (res == null) {
            return defValue;
        } else {
            return res;
        }
    }

    @Override
    public Iterator<String> getInitParameterNames() {
        Preconditions.checkState(config != null, CONFIG_IS_NULL_ERROR_MESSAGE);
        return config.getInitParameterNames();
    }

    public MailetConfig getMailetConfig() {
        return config;
    }

    @Override
    public MailetContext getMailetContext() {
        return getMailetConfig().getMailetContext();
    }

    @Override
    public String getMailetName() {
        Preconditions.checkState(config != null, CONFIG_IS_NULL_ERROR_MESSAGE);
        return config.getMailetName();
    }

    @Override
    public String getName() {
        return getMailetName();
    }

    @Override
    public void init(MailetConfig newConfig) throws MessagingException {
        config = newConfig;
        init();
    }

    public void init() throws MessagingException {
    }

    /**
     * Writes the specified message to a mailet log file.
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
     * exception to the mailet log file.
     *
     * @param message - a String that describes the error or exception
     * @param t - the java.lang.Throwable to be logged
     * @deprecated Prefer using SLF4J LoggingFactory to get a Logger in each class
     */
    @Deprecated
    public void log(String message, Throwable t) {
        LOGGER.error(message, t);
    }

    @Override
    public abstract void service(Mail mail) throws MessagingException;
    
    
    
    protected final void checkInitParameters(Set<String> allowed) throws MessagingException {
        Set<String> bad = Streams.stream(getInitParameterNames())
            .filter(not(allowed::contains))
            .filter(not(ERROR_PARAMETERS::contains))
            .collect(ImmutableSet.toImmutableSet());

        if (!bad.isEmpty()) {
            throw new MessagingException("Unexpected init parameters found: " + bad);
        }
    }

}
