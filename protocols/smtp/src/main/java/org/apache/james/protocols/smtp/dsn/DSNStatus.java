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



package org.apache.james.protocols.smtp.dsn;


public class DSNStatus {
    public static final int SUCCESS = 2;

    public static final int TRANSIENT = 4;

    public static final int PERMANENT = 5;


    public static final int UNDEFINED = 0;

    public static final String UNDEFINED_STATUS = "0.0";

    public static final int ADDRESS = 1;

    public static final String ADDRESS_OTHER = "1.0";

    public static final String ADDRESS_MAILBOX = "1.1";

    public static final String ADDRESS_SYSTEM = "1.2";

    public static final String ADDRESS_SYNTAX = "1.3";

    public static final String ADDRESS_AMBIGUOUS = "1.4";

    public static final String ADDRESS_VALID = "1.5";

    public static final String ADDRESS_MOVED = "1.6";

    public static final String ADDRESS_SYNTAX_SENDER = "1.7";

    public static final String ADDRESS_SYSTEM_SENDER = "1.8";


    public static final int MAILBOX = 2;

    public static final String MAILBOX_OTHER = "2.0";

    public static final String MAILBOX_DISABLED = "2.1";

    public static final String MAILBOX_FULL = "2.2";

    public static final String MAILBOX_MSG_TOO_BIG = "2.3";

    public static final String MAILBOX_LIST_EXPANSION = "2.4";


    public static final int SYSTEM = 3;

    public static final String SYSTEM_OTHER = "3.0";

    public static final String SYSTEM_FULL = "3.1";

    public static final String SYSTEM_NOT_ACCEPTING = "3.2";

    public static final String SYSTEM_NOT_CAPABLE = "3.3";

    public static final String SYSTEM_MSG_TOO_BIG = "3.4";

    public static final String SYSTEM_CFG_ERROR = "3.5";


    public static final int NETWORK = 4;

    public static final String NETWORK_OTHER = "4.0";

    public static final String NETWORK_NO_ANSWER = "4.1";

    public static final String NETWORK_CONNECTION = "4.2";

    public static final String NETWORK_DIR_SERVER = "4.3";

    public static final String NETWORK_ROUTE = "4.4";

    public static final String NETWORK_CONGESTION = "4.5";

    public static final String NETWORK_LOOP = "4.6";

    public static final String NETWORK_EXPIRED = "4.7";


    public static final int DELIVERY = 5;

    public static final String DELIVERY_OTHER = "5.0";

    public static final String DELIVERY_INVALID_CMD = "5.1";

    public static final String DELIVERY_SYNTAX = "5.2";

    public static final String DELIVERY_TOO_MANY_REC = "5.3";

    public static final String DELIVERY_INVALID_ARG = "5.4";

    public static final String DELIVERY_VERSION = "5.5";


    public static final int CONTENT = 6;

    public static final String CONTENT_OTHER = "6.0";

    public static final String CONTENT_UNSUPPORTED = "6.1";

    public static final String CONTENT_CONVERSION_NOT_ALLOWED = "6.2";

    public static final String CONTENT_CONVERSION_NOT_SUPPORTED = "6.3";

    public static final String CONTENT_CONVERSION_LOSS = "6.4";

    public static final String CONTENT_CONVERSION_FAILED = "6.5";


    public static final int SECURITY = 7;

    public static final String SECURITY_OTHER = "7.0";

    public static final String SECURITY_AUTH = "7.1";

    public static final String SECURITY_LIST_EXP = "7.2";

    public static final String SECURITY_CONVERSION = "7.3";

    public static final String SECURITY_UNSUPPORTED = "7.4";

    public static final String SECURITY_CRYPT_FAIL = "7.5";

    public static final String SECURITY_CRYPT_ALGO = "7.6";

    public static final String SECURITY_INTEGRITY = "7.7";



    public static String getStatus(int type, String detail) {
        return type + "." + detail;
    }

    public static String getStatus(int type, int subject, int detail) {
        return type + "." + subject + "." + detail;
    }
}
