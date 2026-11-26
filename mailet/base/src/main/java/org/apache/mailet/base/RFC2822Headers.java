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

public interface RFC2822Headers  {


    String DATE = "Date";


    String FROM = "From";

    String SENDER = "Sender";

    String REPLY_TO = "Reply-To";


    String TO = "To";

    String CC = "Cc";

    String BCC = "Bcc";


    String MESSAGE_ID = "Message-ID";

    String MESSAGE_ID_VARIATION = "Message-Id";

    String IN_REPLY_TO = "In-Reply-To";

    String REFERENCES = "References";


    String SUBJECT = "Subject";

    String COMMENTS = "Comments";

    String KEYWORDS = "Keywords";


    String RESENT_DATE = "Resent-Date";

    String RESENT_FROM = "Resent-From";

    String RESENT_SENDER = "Resent-Sender";

    String RESENT_TO = "Resent-To";

    String RESENT_CC = "Resent-Cc";

    String RESENT_BCC = "Resent-Bcc";

    String RESENT_MESSAGE_ID = "Resent-Message-ID";


    String RETURN_PATH = "Return-Path";

    String RECEIVED = "Received";


    String CONTENT_TYPE = "Content-Type";
}
