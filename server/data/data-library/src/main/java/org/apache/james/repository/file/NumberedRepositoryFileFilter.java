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

package org.apache.james.repository.file;

import java.io.File;
import java.io.FilenameFilter;

public class NumberedRepositoryFileFilter implements FilenameFilter {
    private final String postfix;
    private final String prefix;

    /**
     * Default Constructor
     * 
     * @param extension
     *            the extension for which checked
     */
    public NumberedRepositoryFileFilter(String extension) {
        postfix = extension;
        prefix = ".Repository";
    }

    @Override
    public boolean accept(File file, String name) {
        if (!name.endsWith(postfix)) {
            return false;
        }
        int pos = name.length() - postfix.length();
        if (!Character.isDigit(name.charAt(pos - 1))) {
            return false;
        }
        pos--;
        while (pos >= 1 && Character.isDigit(name.charAt(pos - 1))) {
            pos--;
        }
        return name.substring(0, pos).endsWith(prefix);
    }
}
