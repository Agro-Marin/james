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

import java.util.LinkedList;
import java.util.List;

public abstract class AbstractResponse implements Response {


    private String retCode = null;
    protected final List<CharSequence> lines = new LinkedList<>();
    private boolean endSession = false;
    
    protected AbstractResponse() {
        
    }
    
    public AbstractResponse(String code, CharSequence description) {
        if (code == null) {
            throw new IllegalArgumentException("code can not be null");
        }
        this.setRetCode(code);
        this.appendLine(description);
    }

    public void appendLine(CharSequence line) {
        lines.add(line);
    }
    
    @Override
    public String getRetCode() {
        return retCode;
    }

    public void setRetCode(String retCode) {
        this.retCode = retCode.trim();
    }

   
    @Override
    public boolean isEndSession() {
        return endSession;
    }

    public void setEndSession(boolean endSession) {
        this.endSession = endSession;
    }

    @Override
    public final String toString() {
        return getLines().toString();
    }
    
    public Response immutable() {
        return new Response() {
            
            @Override
            public boolean isEndSession() {
                return AbstractResponse.this.isEndSession();
            }
            
            @Override
            public String getRetCode() {
                return AbstractResponse.this.getRetCode();
            }
            
            @Override
            public List<CharSequence> getLines() {
                return AbstractResponse.this.getLines();
            }
        };
    }

}
