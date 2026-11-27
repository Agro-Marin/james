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

package org.apache.james.imap.decode;

import java.io.IOException;
import java.util.Objects;

import org.apache.james.imap.api.display.HumanReadableText;

public class DecodingException extends IOException {

    private static final long serialVersionUID = 8719349386686261422L;

    private final HumanReadableText key;

    private Throwable t;

    private boolean answeredNo;

    public static DecodingException no(HumanReadableText key, String s, Throwable t) {
        DecodingException exception = new DecodingException(key, s, t);
        exception.answeredNo = true;
        return exception;
    }

    public DecodingException(HumanReadableText key, String s) {
        super(s);
        this.key = key;
    }

    public DecodingException(HumanReadableText key, String s, Throwable t) {
        super(s);
        this.key = key;
        this.t = t;
    }

    public final HumanReadableText getKey() {
        return Objects.requireNonNullElse(this.key, HumanReadableText.ILLEGAL_ARGUMENTS);
    }

    public boolean isAnsweredNo() {
        return answeredNo;
    }

    @Override
    public Throwable getCause() {
        return t;
    }

}
