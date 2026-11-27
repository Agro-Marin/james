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

package org.apache.james.mpt.user;

import java.io.Reader;
import java.io.StringReader;

import org.apache.james.core.Username;
import org.apache.james.mpt.Runner;
import org.apache.james.mpt.api.Monitor;
import org.apache.james.mpt.api.UserAdder;
import org.apache.james.mpt.monitor.NullMonitor;
import org.apache.james.mpt.protocol.ProtocolSessionBuilder;
import org.apache.james.mpt.session.ExternalSessionFactory;
import org.apache.james.util.Port;

public class ScriptedUserAdder implements UserAdder {

    private static final String SCRIPT_NAME = "Add User Script";
    private static final String PASSWORD_VARIABLE_NAME = "password";
    private static final String USER_VARIABLE_NAME = "user";
    
    private final String host;
    private final Port port;
    private final String script;
    private final Monitor monitor;
    
    public ScriptedUserAdder(String host, Port port) {
        this(host, port, (String) null);
    }
    
    public ScriptedUserAdder(String host, Port port, String script) {
        this(host, port, script, new NullMonitor());
    }
    
    public ScriptedUserAdder(String host, Port port, Monitor monitor) {
        this(host, port, null, monitor);
    }
    
    public ScriptedUserAdder(String host, Port port, String script, Monitor monitor) {
        this.host = host;
        this.port = port;
        this.script = script;
        this.monitor = monitor;
    }
    
    @Override
    public void addUser(Username user, String password) throws Exception {
        final StringReader reader = new StringReader(script);
        addUser(user, password, reader);
    }

    public void addUser(Username user, String password, Reader reader) throws Exception {
        final ProtocolSessionBuilder builder = new ProtocolSessionBuilder();
        builder.setVariable(USER_VARIABLE_NAME, user.asString());
        builder.setVariable(PASSWORD_VARIABLE_NAME, password);
        
        final Runner runner = new Runner();
        builder.addProtocolLines(SCRIPT_NAME, reader, runner.getTestElements());
        final ExternalSessionFactory factory = new ExternalSessionFactory(host, port, monitor, null);
        runner.runSessions(factory);
    }

    public String toString() {
        final String TAB = " ";

        return "ScriptedUserAdder ( "
            + super.toString() + TAB
            + "host = " + this.host + TAB
            + "port = " + this.port + TAB
            + "script = " + this.script + TAB
            + "monitor = " + this.monitor + TAB
            + " )";
    }
    
    
}
