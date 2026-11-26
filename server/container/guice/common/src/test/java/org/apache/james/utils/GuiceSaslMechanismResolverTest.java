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

package org.apache.james.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.InvocationTargetException;
import java.util.Optional;

import org.apache.commons.configuration2.BaseHierarchicalConfiguration;
import org.apache.commons.configuration2.HierarchicalConfiguration;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.configuration2.tree.ImmutableNode;
import org.apache.james.protocols.api.sasl.SaslMechanism;
import org.apache.james.protocols.api.sasl.SaslMechanismFactory;
import org.junit.jupiter.api.Test;

import com.google.common.collect.ImmutableList;
import com.google.inject.Module;

class GuiceSaslMechanismResolverTest {
    private static final HierarchicalConfiguration<ImmutableNode> EMPTY_CONFIGURATION = new BaseHierarchicalConfiguration();

    @Test
    void resolveShouldUseEnabledDefaultFactoriesWhenNoFactoryClassIsConfigured() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(),
            ImmutableList.of(factory("PLAIN"), factory("OAUTHBEARER")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("PLAIN", "OAUTHBEARER");
    }

    @Test
    void resolveShouldResolveSimpleFactoryNameFromDefaultSaslPackage() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of("TestingDefaultPackageSaslMechanismFactory"),
            ImmutableList.of(),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("DEFAULT");
    }

    @Test
    void resolveShouldResolveFullyQualifiedFactoryName() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(ExternalFakeSaslMechanismFactory.class.getCanonicalName()),
            ImmutableList.of(),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("EXTERNAL-FAKE");
    }

    @Test
    void resolveShouldUseConfiguredFactoriesInsteadOfDefaults() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(ExternalFakeSaslMechanismFactory.class.getCanonicalName()),
            ImmutableList.of(factory("DEFAULT")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("EXTERNAL-FAKE");
    }

    @Test
    void resolveShouldReuseDefaultFactoryMatchingConfiguredSimpleNameWithoutGuiceLoadingIt() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new FailingGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(ConstructorOnlySaslMechanismFactory.class.getSimpleName()),
            ImmutableList.of(new ConstructorOnlySaslMechanismFactory("LOGIN")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("LOGIN");
    }

    @Test
    void resolveShouldReuseDefaultFactoryMatchingConfiguredFullyQualifiedNameWithoutGuiceLoadingIt() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new FailingGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(ConstructorOnlySaslMechanismFactory.class.getCanonicalName()),
            ImmutableList.of(new ConstructorOnlySaslMechanismFactory("LOGIN")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("LOGIN");
    }

    @Test
    void resolveShouldCreateConfiguredFactoriesFromCurrentServerConfiguration() throws Exception {
        BaseHierarchicalConfiguration firstConfiguration = new BaseHierarchicalConfiguration();
        firstConfiguration.addProperty("auth.example.realm", "FIRST");
        BaseHierarchicalConfiguration secondConfiguration = new BaseHierarchicalConfiguration();
        secondConfiguration.addProperty("auth.example.realm", "SECOND");
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        SaslMechanism firstMechanism = testee.resolve(ImmutableList.of(ConfigurableFakeSaslMechanismFactory.class.getCanonicalName()),
                ImmutableList.of(),
                firstConfiguration)
            .getFirst();
        SaslMechanism secondMechanism = testee.resolve(ImmutableList.of(ConfigurableFakeSaslMechanismFactory.class.getCanonicalName()),
                ImmutableList.of(),
                secondConfiguration)
            .getFirst();

        // THEN each mechanism is created from that server's configuration, not from a global singleton
        assertThat(firstMechanism.name()).isEqualTo("FIRST");
        assertThat(secondMechanism.name()).isEqualTo("SECOND");
    }

    @Test
    void resolveShouldPreserveConfiguredOrderForDistinctMechanisms() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(),
            ImmutableList.of(factory("FIRST"), factory("SECOND"), factory("THIRD")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("FIRST", "SECOND", "THIRD");
    }

    @Test
    void resolveShouldDeduplicateMechanismNamesCaseInsensitively() throws Exception {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        ImmutableList<SaslMechanism> mechanisms = testee.resolve(ImmutableList.of(),
            ImmutableList.of(factory("DUPLICATE"), factory("duplicate")),
            EMPTY_CONFIGURATION);

        assertThat(mechanisms)
            .extracting(SaslMechanism::name)
            .containsExactly("DUPLICATE");
    }

    @Test
    void resolveShouldFailWhenConfiguredFactoryClassDoesNotExist() {
        GuiceSaslMechanismResolver testee = new GuiceSaslMechanismResolver(new ReflectionGuiceLoader());

        assertThatThrownBy(() -> testee.resolve(ImmutableList.of("MissingSaslMechanismFactory"),
            ImmutableList.of(),
            EMPTY_CONFIGURATION))
            .isInstanceOf(ConfigurationException.class)
            .hasMessageContaining("MissingSaslMechanismFactory");
    }

    private static SaslMechanismFactory factory(String mechanismName) {
        return serverConfiguration -> new FixedNameSaslMechanism(mechanismName);
    }

    private static class ConstructorOnlySaslMechanismFactory implements SaslMechanismFactory {
        private final String mechanismName;

        private ConstructorOnlySaslMechanismFactory(String mechanismName) {
            this.mechanismName = mechanismName;
        }

        @Override
        public SaslMechanism create(HierarchicalConfiguration<ImmutableNode> serverConfiguration) {
            return new FixedNameSaslMechanism(mechanismName);
        }
    }

    private static class ReflectionGuiceLoader implements GuiceLoader {
        @Override
        public <T> T instantiate(ClassName className) throws ClassNotFoundException {
            return this.<T>withNamingSheme(NamingScheme.IDENTITY).instantiate(className);
        }

        @Override
        public <T> InvocationPerformer<T> withNamingSheme(NamingScheme namingSheme) {
            return new ReflectionInvocationPerformer<>(namingSheme);
        }

        @Override
        public <T> InvocationPerformer<T> withChildModule(Module childModule) {
            return new ReflectionInvocationPerformer<>(NamingScheme.IDENTITY);
        }
    }

    private static class FailingGuiceLoader extends ReflectionGuiceLoader {
        @Override
        public <T> InvocationPerformer<T> withNamingSheme(NamingScheme namingSheme) {
            return new FailingInvocationPerformer<>();
        }
    }

    private static class FailingInvocationPerformer<T> extends ReflectionInvocationPerformer<T> {
        private FailingInvocationPerformer() {
            super(NamingScheme.IDENTITY);
        }

        @Override
        public T instantiate(ClassName className) {
            throw new AssertionError("Default factory match should not instantiate " + className.getName());
        }
    }

    private static class ReflectionInvocationPerformer<T> implements GuiceLoader.InvocationPerformer<T> {
        private final NamingScheme namingScheme;

        private ReflectionInvocationPerformer(NamingScheme namingScheme) {
            this.namingScheme = namingScheme;
        }

        @Override
        public T instantiate(ClassName className) throws ClassNotFoundException {
            try {
                return locateClass(className).getDeclaredConstructor().newInstance();
            } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
                throw new ClassNotFoundException(className.getName(), e);
            }
        }

        @Override
        public Class<T> locateClass(ClassName className) throws ClassNotFoundException {
            Optional<Class<T>> locatedClass = namingScheme.toFullyQualifiedClassNames(className)
                .map(FullyQualifiedClassName::getName)
                .map(this::tryLocateClass)
                .flatMap(Optional::stream)
                .findFirst();
            return locatedClass.orElseThrow(() -> new ClassNotFoundException(className.getName()));
        }

        @Override
        public GuiceLoader.InvocationPerformer<T> withChildModule(Module childModule) {
            return new ReflectionInvocationPerformer<>(namingScheme);
        }

        @Override
        public GuiceLoader.InvocationPerformer<T> withNamingSheme(NamingScheme namingSheme) {
            return new ReflectionInvocationPerformer<>(namingSheme);
        }

        @SuppressWarnings("unchecked")
        private Optional<Class<T>> tryLocateClass(String className) {
            try {
                return Optional.of((Class<T>) Class.forName(className));
            } catch (ClassNotFoundException e) {
                return Optional.empty();
            }
        }
    }
}
