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

package org.apache.james.imap.api.message.response;

import org.apache.james.imap.api.ImapCommand;
import org.apache.james.imap.api.Tag;
import org.apache.james.imap.api.display.HumanReadableText;

public interface StatusResponseFactory {

    StatusResponse taggedOk(Tag tag, ImapCommand command, HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse taggedNo(Tag tag, ImapCommand command, HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse taggedBad(Tag tag, ImapCommand command, HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse untaggedOk(HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse untaggedNo(HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse untaggedBad(HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse preauth(HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse bye(HumanReadableText displayTextKey, StatusResponse.ResponseCode code);

    StatusResponse taggedOk(Tag tag, ImapCommand command, HumanReadableText displayTextKey);

    StatusResponse taggedNo(Tag tag, ImapCommand command, HumanReadableText displayTextKey);

    StatusResponse taggedBad(Tag tag, ImapCommand command, HumanReadableText displayTextKey);

    StatusResponse untaggedOk(HumanReadableText displayTextKey);

    StatusResponse untaggedNo(HumanReadableText displayTextKey);

    StatusResponse untaggedBad(HumanReadableText displayTextKey);

    StatusResponse preauth(HumanReadableText displayTextKey);

    StatusResponse bye(HumanReadableText displayTextKey);

}
