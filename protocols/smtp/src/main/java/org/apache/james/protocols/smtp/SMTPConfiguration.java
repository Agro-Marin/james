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



package org.apache.james.protocols.smtp;

import java.util.Locale;
import java.util.Set;

import org.apache.james.protocols.api.ProtocolConfiguration;

import com.google.common.collect.ImmutableSet;


public interface SMTPConfiguration extends ProtocolConfiguration {
    record SenderVerificationConfiguration(SenderVerificationMode mode, boolean allowUnauthenticatedSender) {

    }

    enum SenderVerificationMode {
        STRICT,
        RELAXED,
        DISABLED;

        public static SenderVerificationMode parse(String value) {
            return switch (value.toLowerCase(Locale.US).trim()) {
                case "true", "strict" -> STRICT;
                case "false", "disabled" -> DISABLED;
                case "relaxed" -> RELAXED;
                default -> throw new RuntimeException("SenderVerificationMode: unsupported value '" + value + "'");
            };
        }
    }

    long getMaxMessageSize();

    default SMTPErrorMessages errorMessages() {
        return SMTPErrorMessages.DEFAULT;
    }

    boolean isRelayingAllowed(String remoteIP);

    boolean isAuthAnnounced(String remoteIP, boolean tlsStarted);

    SenderVerificationConfiguration senderVerificationConfiguration();
    
    boolean useHeloEhloEnforcement();
    
    boolean useAddressBracketsEnforcement();

    default Set<String> disabledFeatures() {
        return ImmutableSet.of();
    }

}
