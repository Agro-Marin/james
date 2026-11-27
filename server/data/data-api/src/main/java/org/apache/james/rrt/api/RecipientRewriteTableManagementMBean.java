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

package org.apache.james.rrt.api;

import java.util.Map;

import org.apache.james.rrt.lib.Mappings;

public interface RecipientRewriteTableManagementMBean {

    void addRegexMapping(String user, String domain, String regex) throws Exception;

    void removeRegexMapping(String user, String domain, String regex) throws Exception;

    void addAddressMapping(String fromUser, String fromDomain, String toAddress) throws Exception;

    void removeAddressMapping(String fromUser, String fromDomain, String toAddress) throws Exception;

    void addErrorMapping(String user, String domain, String error) throws Exception;

    void removeErrorMapping(String user, String domain, String error) throws Exception;

    void addDomainMapping(String domain, String targetDomain) throws Exception;

    void removeDomainMapping(String domain, String targetDomain) throws Exception;

    Mappings getDomainMappings(String domain) throws Exception;

    Mappings getUserDomainMappings(String user, String domain) throws Exception;

    void addMapping(String user, String domain, String mapping) throws Exception;

    void removeMapping(String user, String domain, String mapping) throws Exception;

    Map<String, Mappings> getAllMappings() throws Exception;
}
