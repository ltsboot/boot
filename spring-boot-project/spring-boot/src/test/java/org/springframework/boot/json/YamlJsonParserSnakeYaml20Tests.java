/*
 * Copyright 2012-2023 the original author or authors.
 * Modifications Copyright 2026 the ltsboot contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.boot.json;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.composer.ComposerException;

import org.springframework.boot.testsupport.classpath.ClassPathOverrides;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Tests for {@link YamlJsonParser} with SnakeYAML 2.0.
 *
 * @author ltsboot contributors
 */
@ClassPathOverrides("org.yaml:snakeyaml:2.0")
class YamlJsonParserSnakeYaml20Tests extends YamlJsonParserTests {

	@Test
	@Override
	void customTypesAreNotLoaded() {
		// SnakeYAML 2.x denies global tags by default before the constructor is reached
		assertThatExceptionOfType(ComposerException.class)
			.isThrownBy(() -> getParser().parseMap("{value: !!java.net.URL [\"http://localhost:9000/\"]}"))
			.withMessageContaining("Global tag is not allowed: tag:yaml.org,2002:java.net.URL");
	}

}
