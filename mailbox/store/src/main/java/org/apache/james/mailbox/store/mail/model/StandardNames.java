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
package org.apache.james.mailbox.store.mail.model;

public class StandardNames {
    public static final String NAMESPACE_RFC_2045 = "http://james.apache.org/rfc2045";
    
    public static final String MIME_CONTENT_TYPE_SPACE = NAMESPACE_RFC_2045 + "/Content-Type";
    
    public static final String MIME_CONTENT_TYPE_PARAMETER_SPACE = MIME_CONTENT_TYPE_SPACE + "/params";
    
    public static final String MIME_CONTENT_TYPE_PARAMETER_CHARSET_NAME = "charset";
    
    public static final String MIME_MIME_TYPE_SPACE = MIME_CONTENT_TYPE_SPACE;
    
    public static final String MIME_MEDIA_TYPE_NAME = "type";
    
    public static final String MIME_SUB_TYPE_NAME = "subtype";
    
    public static final String MIME_CONTENT_ID_SPACE = NAMESPACE_RFC_2045;
    
    public static final String MIME_CONTENT_ID_NAME = "Content-ID";
    
    public static final String MIME_CONTENT_DESCRIPTION_SPACE = NAMESPACE_RFC_2045;
    
    public static final String MIME_CONTENT_DESCRIPTION_NAME = "Content-Description";
    
    public static final String MIME_CONTENT_TRANSFER_ENCODING_SPACE = NAMESPACE_RFC_2045;
    
    public static final String MIME_CONTENT_TRANSFER_ENCODING_NAME = "Content-Transfer-Encoding";
    
    public static final String NAMESPACE_RFC_2557 = "http://james.apache.org/rfc2557";
    
    public static final String MIME_CONTENT_LOCATION_SPACE = NAMESPACE_RFC_2557;
    
    public static final String MIME_CONTENT_LOCATION_NAME = "Content-Location";
   
   public static final String NAMESPACE_RFC_1864 = "http://james.apache.org/rfc1864";
   
   public static final String MIME_CONTENT_MD5_SPACE = NAMESPACE_RFC_1864;
   
   public static final String MIME_CONTENT_MD5_NAME = "Content-MD5";
   
   public static final String NAMESPACE_RFC_1766 = "http://james.apache.org/rfc1766";
   
   public static final String MIME_CONTENT_LANGUAGE_SPACE = NAMESPACE_RFC_1766;
   
   public static final String MIME_CONTENT_LANGUAGE_NAME = "Content-Language";
   
   public static final String NAMESPACE_RFC_2183 = "http://james.apache.org/rfc2183";
   
   public static final String MIME_CONTENT_DISPOSITION_SPACE = NAMESPACE_RFC_2183 + "Content-Disposition";
   
   public static final String MIME_CONTENT_DISPOSITION_TYPE_NAME = "disposition-type";
   
   public static final String MIME_CONTENT_DISPOSITION_PARAMETER_SPACE = MIME_CONTENT_DISPOSITION_SPACE + "/params";
}
