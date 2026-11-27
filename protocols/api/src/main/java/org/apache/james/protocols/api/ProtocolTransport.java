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

package org.apache.james.protocols.api;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Optional;

import javax.net.ssl.SSLSession;

import org.apache.james.protocols.api.handler.LineHandler;

public interface ProtocolTransport {

    InetSocketAddress getRemoteAddress();

    InetSocketAddress getLocalAddress();

    
    String getId();

    boolean isTLSStarted();

    boolean isStartTLSSupported();

    Optional<SSLSession> getSSLSession();

    boolean isProxyRequired();

    void writeResponse(Response response, ProtocolSession session);

    void popLineHandler();

    void pushLineHandler(LineHandler<? extends ProtocolSession> overrideCommandHandler, ProtocolSession session);
    
    
    void setReadable(boolean readable);

    boolean isReadable();

    default void schedule(Runnable runnable, Duration waitDelay) {
        throw new RuntimeException("Not supported");
    }
}
