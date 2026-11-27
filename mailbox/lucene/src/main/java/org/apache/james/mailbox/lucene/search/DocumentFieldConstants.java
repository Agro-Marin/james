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

package org.apache.james.mailbox.lucene.search;

import java.util.function.Function;

import jakarta.mail.Flags;

import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.store.mail.model.MailboxMessage;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;

public interface DocumentFieldConstants {

    String ID_FIELD = "id";


    String UID_FIELD = "uid";

    String HAS_ATTACHMENT_FIELD = "hasAttachment";

    String FLAGS_FIELD = "flags";

    String SIZE_FIELD = "size";

    String BODY_FIELD = "body";

    String PREFIX_HEADER_FIELD = "header_";

    String HEADERS_FIELD = "headers";

    String MODSEQ_FIELD = "modSeq";

    String THREAD_ID_FIELD = "threadId";

    String TO_FIELD = "to";

    String FIRST_TO_MAILBOX_NAME_FIELD = "firstToMailboxName";

    String CC_FIELD = "cc";

    String FIRST_CC_MAILBOX_NAME_FIELD = "firstCcMailboxName";


    String FROM_FIELD = "from";

    String FIRST_FROM_MAILBOX_NAME_FIELD = "firstFromMailboxName";

    String BCC_FIELD = "bcc";


    String BASE_SUBJECT_FIELD = "baseSubject";
    String SUBJECT_FIELD = "subject";

    String INTERNAL_DATE_FIELD_YEAR_RESOLUTION = "internaldateYearResolution";


    String INTERNAL_DATE_FIELD_MONTH_RESOLUTION = "internaldateMonthResolution";

    String INTERNAL_DATE_FIELD_DAY_RESOLUTION = "internaldateDayResolution";

    String INTERNAL_DATE_FIELD_HOUR_RESOLUTION = "internaldateHourResolution";

    String INTERNAL_DATE_FIELD_MINUTE_RESOLUTION = "internaldateMinuteResolution";

    String INTERNAL_DATE_FIELD_SECOND_RESOLUTION = "internaldateSecondResolution";


    String INTERNAL_DATE_FIELD_MILLISECOND_RESOLUTION = "internaldateMillisecondResolution";

    String SAVE_DATE_FIELD_YEAR_RESOLUTION = "saveDateYearResolution";

    String SAVE_DATE_FIELD_MONTH_RESOLUTION = "saveDateMonthResolution";

    String SAVE_DATE_FIELD_DAY_RESOLUTION = "saveDateDayResolution";

    String SAVE_DATE_FIELD_HOUR_RESOLUTION = "saveDateHourResolution";

    String SAVE_DATE_FIELD_MINUTE_RESOLUTION = "saveDateMinuteResolution";

    String SAVE_DATE_FIELD_SECOND_RESOLUTION = "saveDateSecondResolution";

    String MAILBOX_ID_FIELD = "mailboxid";

    String USERS = "userSession";
    String MESSAGE_ID_FIELD = "messageid";

    String SENT_DATE_FIELD_YEAR_RESOLUTION = "sentdateYearResolution";


    String SENT_DATE_FIELD_MONTH_RESOLUTION = "sentdateMonthResolution";

    String SENT_DATE_FIELD_DAY_RESOLUTION = "sentdateDayResolution";

    String SENT_DATE_FIELD_HOUR_RESOLUTION = "sentdateHourResolution";

    String SENT_DATE_FIELD_MINUTE_RESOLUTION = "sentdateMinuteResolution";

    String SENT_DATE_FIELD_SECOND_RESOLUTION = "sentdateSecondResolution";


    String SENT_DATE_FIELD_MILLISECOND_RESOLUTION = "sentdateMillisecondResolution";

    String SENT_DATE_SORT_FIELD_MILLISECOND_RESOLUTION = "sentdateSort";

    String ATTACHMENTS = "attachments";

    interface Attachment {
        String TEXT_CONTENT = "textContent";
        String MEDIA_TYPE = "mediaType";
        String SUBTYPE = "subtype";
        String CONTENT_DISPOSITION = "contentDisposition";
        String FILENAME = "fileName";
        String FILE_EXTENSION = "fileExtension";
    }

    Function<String, String> ATTACHMENT_FIELD_FUNCTION = (fieldName) -> ATTACHMENTS + "." + fieldName;

    String ATTACHMENT_TEXT_CONTENT_FIELD = ATTACHMENT_FIELD_FUNCTION.apply(Attachment.TEXT_CONTENT);
    String ATTACHMENT_FILE_NAME_FIELD = ATTACHMENT_FIELD_FUNCTION.apply(Attachment.FILENAME);

}
