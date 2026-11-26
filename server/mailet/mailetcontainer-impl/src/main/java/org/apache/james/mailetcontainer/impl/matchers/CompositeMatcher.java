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

package org.apache.james.mailetcontainer.impl.matchers;

import java.util.List;

import org.apache.mailet.Matcher;

public interface CompositeMatcher extends Matcher {

    /**
     * @return Immutable list for the child matchers
     */
    List<Matcher> getMatchers();

    /**
     * Add a child matcher to this composite matcher. This is called by
     * SpoolManager.setupMatcher()
     * 
     * @param matcher
     *            Matcher is the child that this composite treats.
     */
    void add(Matcher matcher);

}
