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

package org.apache.james.transport.matchers;

import java.util.Collection;

import org.apache.james.core.Domain;
import org.apache.james.core.MailAddress;
import org.apache.mailet.Experimental;
import org.apache.mailet.Mail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Experimental
public class SenderInFakeDomain extends AbstractNetworkMatcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(SenderInFakeDomain.class);

    @Override
    public Collection<MailAddress> match(Mail mail) {
        if (!mail.hasSender()) {
            return null;
        }
        Domain domain = mail.getMaybeSender().get().getDomain();
        @SuppressWarnings("deprecation")
        Collection<String> servers = getMailetContext().getMailServers(domain);
        if (servers.size() == 0) {
            LOGGER.info("No MX, A, or CNAME record found for domain: {}", domain);
            return mail.getRecipients();
        } else if (matchNetwork(servers.iterator().next())) {
            LOGGER.info("Banned IP found for domain: {}", domain);
            LOGGER.info(" --> :{}", servers.iterator().next());
            return mail.getRecipients();
        } else {

            return null;
        }
    }
}
