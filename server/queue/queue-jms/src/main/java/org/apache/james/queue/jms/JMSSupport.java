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
package org.apache.james.queue.jms;

public interface JMSSupport {

    String JAMES_MAIL_RECIPIENTS = "JAMES_MAIL_RECIPIENTS";

    String JAMES_MAIL_SENDER = "JAMES_MAIL_SENDER";

    String JAMES_MAIL_ERROR_MESSAGE = "JAMES_MAIL_ERROR_MESSAGE";

    String JAMES_MAIL_LAST_UPDATED = "JAMES_MAIL_LAST_UPDATED";

    String JAMES_MAIL_MESSAGE_SIZE = "JAMES_MAIL_MESSAGE_SIZE";

    String JAMES_MAIL_NAME = "JAMES_MAIL_NAME";

    String JAMES_MAIL_PER_RECIPIENT_HEADERS = "JAMES_MAIL_PER_RECIPIENT_HEADERS";

    String JAMES_MAIL_SEPARATOR = ";";

    String JAMES_MAIL_REMOTEHOST = "JAMES_MAIL_REMOTEHOST";

    String JAMES_MAIL_REMOTEADDR = "JAMES_MAIL_REMOTEADDR";

    String JAMES_MAIL_STATE = "JAMES_MAIL_STATE";

    String JAMES_MAIL_ATTRIBUTE_NAMES = "JAMES_MAIL_ATTRIBUTE_NAMES";

    String JAMES_NEXT_DELIVERY = "JAMES_NEXT_DELIVERY";

}
