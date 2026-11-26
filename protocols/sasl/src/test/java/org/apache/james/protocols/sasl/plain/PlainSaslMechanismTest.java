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

package org.apache.james.protocols.sasl.plain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.james.core.Username;
import org.apache.james.protocols.api.sasl.SaslAuthenticationResult;
import org.apache.james.protocols.api.sasl.SaslAuthenticator;
import org.apache.james.protocols.api.sasl.SaslExchange;
import org.apache.james.protocols.api.sasl.SaslFailure;
import org.apache.james.protocols.api.sasl.SaslIdentity;
import org.apache.james.protocols.api.sasl.SaslInitialRequest;
import org.apache.james.protocols.api.sasl.SaslStep;
import org.junit.jupiter.api.Test;

class PlainSaslMechanismTest {
    private static final Username AUTHENTICATION_ID = Username.of("user@example.com");
    private static final Username AUTHORIZATION_ID = Username.of("delegated@example.com");
    private static final String PASSWORD = "secret";

    private final PlainSaslMechanism testee = new PlainSaslMechanism();

    @Test
    void shouldBeAvailableOnClearTransportByDefault() {
        assertThat(testee.isAvailableOnTransport(false)).isTrue();
    }

    @Test
    void shouldNotBeAvailableOnClearTransportWhenSslIsRequired() {
        assertThat(new PlainSaslMechanism(true, true).isAvailableOnTransport(false)).isFalse();
    }

    @Test
    void shouldBeAvailableOnEncryptedTransportWhenSslIsRequired() {
        assertThat(new PlainSaslMechanism(true, true).isAvailableOnTransport(true)).isTrue();
    }

    @Test
    void shouldNotBeAvailableWhenDisabled() {
        assertThat(new PlainSaslMechanism(false, false).isAvailableOnTransport(true)).isFalse();
    }

    @Test
    void shouldChallengeWhenNoInitialResponse() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME, Optional.empty());

        SaslStep firstStep = testee.start(request, authenticating()).firstStep();

        assertThat(firstStep).isEqualTo(new SaslStep.Challenge(Optional.empty()));
    }

    @Test
    void shouldAuthenticateInitialResponseWithoutDelegation() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME,
            Optional.of(bytes("\0" + AUTHENTICATION_ID.asString() + "\0" + PASSWORD)));

        SaslStep step = testee.start(request, authenticating()).firstStep();

        assertThat(step).isEqualTo(new SaslStep.Success(new SaslIdentity(AUTHENTICATION_ID, AUTHENTICATION_ID), Optional.empty()));
    }

    @Test
    void shouldAuthenticateContinuationResponseWithDelegation() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME, Optional.empty());
        SaslExchange exchange = testee.start(request, authenticating());

        SaslStep step = exchange.onResponse(bytes(AUTHORIZATION_ID.asString() + "\0" + AUTHENTICATION_ID.asString() + "\0" + PASSWORD));

        assertThat(step).isEqualTo(new SaslStep.Success(new SaslIdentity(AUTHENTICATION_ID, AUTHORIZATION_ID), Optional.empty()));
    }

    @Test
    void shouldAcceptTwoPartResponseWithoutAuthorizationIdentity() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME,
            Optional.of(bytes(AUTHENTICATION_ID.asString() + "\0" + PASSWORD)));

        SaslStep step = testee.start(request, authenticating()).firstStep();

        assertThat(step).isEqualTo(new SaslStep.Success(new SaslIdentity(AUTHENTICATION_ID, AUTHENTICATION_ID), Optional.empty()));
    }

    @Test
    void shouldPassPasswordUnmodifiedToAuthenticator() {
        AtomicReference<String> capturedPassword = new AtomicReference<>();
        String whitespacePassword = "   ";
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME,
            Optional.of(bytes("\0" + AUTHENTICATION_ID.asString() + "\0" + whitespacePassword)));

        testee.start(request, authenticating(capturedPassword)).firstStep();

        assertThat(capturedPassword).hasValue(whitespacePassword);
    }

    @Test
    void shouldReturnAuthenticatorFailure() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME,
            Optional.of(bytes("\0" + AUTHENTICATION_ID.asString() + "\0" + PASSWORD)));
        SaslFailure failure = SaslFailure.invalidCredentials(AUTHENTICATION_ID, Optional.empty(), "rejected");

        SaslStep step = testee.start(request, rejecting(failure)).firstStep();

        assertThat(step).isEqualTo(new SaslStep.Failure(failure));
    }

    @Test
    void shouldFailMalformedResponse() {
        SaslInitialRequest request = new SaslInitialRequest(PlainSaslMechanism.NAME,
            Optional.of(bytes("missing-separators")));

        SaslStep step = testee.start(request, authenticating()).firstStep();

        assertThat(step).isEqualTo(new SaslStep.Failure(SaslFailure.malformed("Malformed authentication command.")));
    }

    private static SaslAuthenticator authenticating() {
        return authenticating(new AtomicReference<>());
    }

    private static SaslAuthenticator authenticating(AtomicReference<String> capturedPassword) {
        return new SaslAuthenticator() {
            @Override
            public SaslAuthenticationResult authenticatePassword(Username authenticationId, Optional<Username> authorizationId, String password) {
                capturedPassword.set(password);
                return new SaslAuthenticationResult.Success(new SaslIdentity(authenticationId, authorizationId.orElse(authenticationId)));
            }

            @Override
            public SaslAuthenticationResult authorize(SaslIdentity identity) {
                return new SaslAuthenticationResult.Success(identity);
            }
        };
    }

    private static SaslAuthenticator rejecting(SaslFailure failure) {
        return new SaslAuthenticator() {
            @Override
            public SaslAuthenticationResult authenticatePassword(Username authenticationId, Optional<Username> authorizationId, String password) {
                return new SaslAuthenticationResult.Failure(failure);
            }

            @Override
            public SaslAuthenticationResult authorize(SaslIdentity identity) {
                return new SaslAuthenticationResult.Success(identity);
            }
        };
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
