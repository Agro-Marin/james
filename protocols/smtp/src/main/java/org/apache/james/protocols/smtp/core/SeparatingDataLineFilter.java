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
package org.apache.james.protocols.smtp.core;

import org.apache.james.protocols.api.Response;
import org.apache.james.protocols.api.handler.LineHandler;
import org.apache.james.protocols.smtp.SMTPSession;

public abstract class SeparatingDataLineFilter implements DataLineFilter {
    @Override
    public final Response onLine(SMTPSession session, byte[] line, LineHandler<SMTPSession> next) {
        if (!session.headerComplete()) {
            if (line.length == 2) {
                if (line[0] == '\r' && line[1] == '\n') {
                    Response response = onSeparatorLine(session, line, next);
                    session.setHeaderComplete(true);
                    return response;
                }
            }
            return onHeadersLine(session, line, next);
        }
        
        return onBodyLine(session, line, next);
    }
    
    protected Response onSeparatorLine(SMTPSession session, byte[] line, LineHandler<SMTPSession> next) {
        return next.onLine(session, line);
    }
    
    protected Response onHeadersLine(SMTPSession session, byte[] line, LineHandler<SMTPSession> next) {
        return next.onLine(session, line);
    }
    
    protected Response onBodyLine(SMTPSession session, byte[] line, LineHandler<SMTPSession> next) {
        return next.onLine(session, line);
    }
}
