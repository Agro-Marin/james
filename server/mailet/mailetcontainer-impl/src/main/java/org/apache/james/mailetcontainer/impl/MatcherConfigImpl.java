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

package org.apache.james.mailetcontainer.impl;

import org.apache.mailet.MailetContext;
import org.apache.mailet.MatcherConfig;

public class MatcherConfigImpl implements MatcherConfig {

    private String condition;

    private String name;

    private MailetContext context;

    @Override
    public String getCondition() {
        return condition;
    }

    public void setCondition(String newCondition) {
        condition = newCondition;
    }

    @Override
    public String getMatcherName() {
        return name;
    }

    public void setMatcherName(String newName) {
        name = newName;
    }

    @Override
    public MailetContext getMailetContext() {
        return context;
    }

    public void setMailetContext(MailetContext newContext) {
        context = newContext;
    }
}
