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

package org.springframework.boot.autoconfigure.graphql.servlet;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import graphql.schema.idl.TypeRuntimeWiring;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.graphql.GraphQlAutoConfiguration;
import org.springframework.boot.autoconfigure.graphql.GraphQlTestDataFetchers;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.assertj.AssertableWebApplicationContext;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.webmvc.GraphQlHttpHandler;
import org.springframework.graphql.server.webmvc.GraphQlWebSocketHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.socket.server.support.WebSocketHttpRequestHandler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for {@link GraphQlWebMvcAutoConfiguration}.
 *
 * @author Brian Clozel
 */
class GraphQlWebMvcAutoConfigurationTests {

	private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(DispatcherServletAutoConfiguration.class,
				WebMvcAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class,
				JacksonAutoConfiguration.class, GraphQlAutoConfiguration.class, GraphQlWebMvcAutoConfiguration.class))
		.withUserConfiguration(DataFetchersConfiguration.class, CustomWebInterceptor.class)
		.withPropertyValues("spring.main.web-application-type=servlet", "spring.graphql.graphiql.enabled=true",
				"spring.graphql.schema.printer.enabled=true", "spring.graphql.cors.allowed-origins=https://example.com",
				"spring.graphql.cors.allowed-methods=POST", "spring.graphql.cors.allow-credentials=true");

	@Test
	void shouldContributeDefaultBeans() {
		this.contextRunner.run((context) -> assertThat(context).hasSingleBean(GraphQlHttpHandler.class)
			.hasSingleBean(WebGraphQlHandler.class)
			.doesNotHaveBean(GraphQlWebSocketHandler.class));
	}

	@Test
	void simpleQueryShouldWork() {
		testWith((mockMvc) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";
			MvcResult result = mockMvc.perform(post("/graphql").content("{\"query\": \"" + query + "\"}")).andReturn();
			mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_GRAPHQL))
				.andExpect(jsonPath("data.bookById.name").value("GraphQL for beginners"));
		});
	}

	@Test
	void httpGetQueryShouldBeSupported() {
		testWith((mockMvc) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";
			mockMvc.perform(get("/graphql?query={query}", "{\"query\": \"" + query + "\"}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", "POST"));
		});
	}

	@Test
	void shouldRejectMissingQuery() {
		testWith((mockMvc) -> mockMvc.perform(post("/graphql").content("{}")).andExpect(status().isBadRequest()));
	}

	@Test
	void shouldRejectQueryWithInvalidJson() {
		testWith((mockMvc) -> mockMvc.perform(post("/graphql").content(":)")).andExpect(status().isBadRequest()));
	}

	@Test
	void shouldConfigureWebInterceptors() {
		testWith((mockMvc) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";
			MvcResult result = mockMvc.perform(post("/graphql").content("{\"query\": \"" + query + "\"}")).andReturn();
			mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Custom-Header", "42"));
		});
	}

	@Test
	void shouldExposeSchemaEndpoint() {
		testWith((mockMvc) -> mockMvc.perform(get("/graphql/schema"))
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.TEXT_PLAIN))
			.andExpect(content().string(Matchers.containsString("type Book"))));
	}

	@Test
	void shouldExposeGraphiqlEndpoint() {
		testWith((mockMvc) -> {
			mockMvc.perform(get("/graphiql"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("http://localhost/graphiql?path=/graphql"));
			mockMvc.perform(get("/graphiql?path=/graphql"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.TEXT_HTML));
		});
	}

	@Test
	void graphiqlPageShouldPinVersionsAndRequireSubresourceIntegrity() {
		testWith((mockMvc) -> {
			String html = mockMvc.perform(get("/graphiql?path=/graphql"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.TEXT_HTML))
				.andReturn()
				.getResponse()
				.getContentAsString();
			assertThat(html).doesNotContain("unpkg.com/react@16").doesNotContain("unpkg.com/graphiql/");
			Pattern semverPattern = Pattern.compile("@\\d+\\.\\d+\\.\\d+");
			Matcher linkMatcher = Pattern.compile("<link\\b[^>]*>", Pattern.DOTALL).matcher(html);
			int externalLinks = 0;
			while (linkMatcher.find()) {
				String tag = linkMatcher.group();
				if (tag.contains("http://") || tag.contains("https://")) {
					externalLinks++;
					assertThat(semverPattern.matcher(tag).find()).as("Pinned version in %s", tag).isTrue();
					assertThat(tag).contains("integrity=\"sha384-").contains("crossorigin=\"anonymous\"");
				}
			}
			assertThat(externalLinks).isGreaterThan(0);
			Matcher scriptMatcher = Pattern.compile("<script\\b[^>]*>", Pattern.DOTALL).matcher(html);
			while (scriptMatcher.find()) {
				String tag = scriptMatcher.group();
				if (tag.contains("http://") || tag.contains("https://")) {
					assertThat(semverPattern.matcher(tag).find()).as("Pinned version in %s", tag).isTrue();
					assertThat(tag).contains("integrity=\"sha384-").contains("crossorigin=\"anonymous\"");
				}
			}
			Matcher importMapMatcher = Pattern.compile("<script\\s+type=\"importmap\">(.*?)</script>", Pattern.DOTALL)
				.matcher(html);
			assertThat(importMapMatcher.find()).as("Import map with SRI integrity entries").isTrue();
			JsonNode importMap = new ObjectMapper().readTree(importMapMatcher.group(1));
			JsonNode imports = importMap.path("imports");
			JsonNode integrity = importMap.path("integrity");
			assertThat(imports.isObject() && imports.size() > 0).isTrue();
			assertThat(integrity.isObject() && integrity.size() > 0).isTrue();
			imports.fields().forEachRemaining((entry) -> {
				String url = entry.getValue().asText();
				if (url.startsWith("http://") || url.startsWith("https://")) {
					assertThat(semverPattern.matcher(url).find()).as("Pinned version in %s", url).isTrue();
					if (!url.endsWith("/")) {
						assertThat(integrity.has(url)).as("SRI entry for %s", url).isTrue();
						assertThat(integrity.get(url).asText()).startsWith("sha384-");
					}
				}
			});
		});
	}

	@Test
	void graphiqlPageShouldEnforceSameOriginUrls() {
		testWith((mockMvc) -> {
			String html = mockMvc.perform(get("/graphiql?path=/graphql"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
			assertThat(html).doesNotContain("${location.host}${path}")
				.doesNotContain("${location.host}${wsPath}")
				.contains("new URL(path,")
				.contains("url.origin !== location.origin")
				.contains("new URL(wsPath,")
				.contains("subscriptionUrl.origin !== wsOrigin");
		});
	}

	@Test
	void graphiqlEndpointShouldRejectCrossOriginPathParameters() {
		testWith((mockMvc) -> {
			mockMvc.perform(get("/graphiql").queryParam("path", "@attacker.example/graphql"))
				.andExpect(status().isBadRequest());
			mockMvc.perform(get("/graphiql").queryParam("path", "//attacker.example/graphql"))
				.andExpect(status().isBadRequest());
			mockMvc.perform(get("/graphiql").queryParam("path", "https://attacker.example/graphql"))
				.andExpect(status().isBadRequest());
			mockMvc.perform(get("/graphiql").queryParam("path", "/\\attacker.example/graphql"))
				.andExpect(status().isBadRequest());
			mockMvc
				.perform(get("/graphiql").queryParam("path", "/graphql").queryParam("wsPath", "@attacker.example/ws"))
				.andExpect(status().isBadRequest());
			mockMvc
				.perform(get("/graphiql").queryParam("path", "/graphql").queryParam("wsPath", "//attacker.example/ws"))
				.andExpect(status().isBadRequest());
			mockMvc
				.perform(get("/graphiql").queryParam("path", "/graphql")
					.queryParam("wsPath", "wss://attacker.example/ws"))
				.andExpect(status().isBadRequest());
			mockMvc
				.perform(get("/graphiql").queryParam("path", "/graphql")
					.queryParam("path", "//attacker.example/graphql"))
				.andExpect(status().isBadRequest());
			mockMvc.perform(get("/graphiql").queryParam("path", "/app/graphql").queryParam("wsPath", "/app/ws"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.TEXT_HTML));
		});
	}

	@Test
	void shouldSupportCors() {
		testWith((mockMvc) -> {
			String query = "{" + "  bookById(id: \\\"book-1\\\"){ " + "    id" + "    name" + "    pageCount"
					+ "    author" + "  }" + "}";
			MvcResult result = mockMvc
				.perform(post("/graphql").header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
					.header(HttpHeaders.ORIGIN, "https://example.com")
					.content("{\"query\": \"" + query + "\"}"))
				.andReturn();
			mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andExpect(header().stringValues(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://example.com"))
				.andExpect(header().stringValues(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
		});
	}

	@Test
	void shouldConfigureWebSocketBeans() {
		this.contextRunner.withPropertyValues("spring.graphql.websocket.path=/ws")
			.run((context) -> assertThat(context).hasSingleBean(GraphQlWebSocketHandler.class));
	}

	@Test
	void webSocketHandshakeShouldRejectCrossOriginRequestByDefault() {
		this.contextRunner
			.withPropertyValues("spring.graphql.websocket.path=/ws", "spring.graphql.cors.allowed-origins=")
			.run((context) -> {
				MockHttpServletResponse response = new MockHttpServletResponse();
				assertThat(webSocketHandshake(context, "https://attacker.example", response)).isFalse();
				assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
			});
	}

	@Test
	void webSocketHandshakeShouldAcceptSameOriginRequestByDefault() {
		this.contextRunner
			.withPropertyValues("spring.graphql.websocket.path=/ws", "spring.graphql.cors.allowed-origins=")
			.run((context) -> assertThat(webSocketHandshake(context, "http://localhost", new MockHttpServletResponse()))
				.isTrue());
	}

	@Test
	void webSocketHandshakeShouldAcceptAllowedOrigin() {
		this.contextRunner.withPropertyValues("spring.graphql.websocket.path=/ws")
			.run((context) -> assertThat(
					webSocketHandshake(context, "https://example.com", new MockHttpServletResponse()))
				.isTrue());
	}

	@Test
	void webSocketHandshakeShouldAcceptAllowedOriginPattern() {
		this.contextRunner
			.withPropertyValues("spring.graphql.websocket.path=/ws", "spring.graphql.cors.allowed-origins=",
					"spring.graphql.cors.allowed-origin-patterns=https://*.example.org")
			.run((context) -> {
				assertThat(webSocketHandshake(context, "https://app.example.org", new MockHttpServletResponse()))
					.isTrue();
				assertThat(webSocketHandshake(context, "https://example.com", new MockHttpServletResponse())).isFalse();
			});
	}

	private boolean webSocketHandshake(AssertableWebApplicationContext context, String origin,
			MockHttpServletResponse servletResponse) throws Exception {
		HandlerMapping mapping = context.getBean("graphQlWebSocketMapping", HandlerMapping.class);
		MockHttpServletRequest servletRequest = new MockHttpServletRequest("GET", "/ws");
		servletRequest.addHeader(HttpHeaders.UPGRADE, "websocket");
		servletRequest.addHeader(HttpHeaders.CONNECTION, "Upgrade");
		servletRequest.addHeader(HttpHeaders.ORIGIN, origin);
		HandlerExecutionChain chain = mapping.getHandler(servletRequest);
		assertThat(chain).isNotNull();
		WebSocketHttpRequestHandler handler = (WebSocketHttpRequestHandler) chain.getHandler();
		ServerHttpRequest request = new ServletServerHttpRequest(servletRequest);
		ServerHttpResponse response = new ServletServerHttpResponse(servletResponse);
		for (HandshakeInterceptor interceptor : handler.getHandshakeInterceptors()) {
			if (!interceptor.beforeHandshake(request, response, handler.getWebSocketHandler(), new HashMap<>())) {
				return false;
			}
		}
		return true;
	}

	@Test
	void routerFunctionShouldHaveOrderZero() {
		this.contextRunner.withUserConfiguration(CustomRouterFunctions.class).run((context) -> {
			Map<String, ?> beans = context.getBeansOfType(RouterFunction.class);
			Object[] ordered = context.getBeanProvider(RouterFunction.class).orderedStream().toArray();
			assertThat(beans.get("before")).isSameAs(ordered[0]);
			assertThat(beans.get("graphQlRouterFunction")).isSameAs(ordered[1]);
			assertThat(beans.get("after")).isSameAs(ordered[2]);
		});
	}

	private void testWith(MockMvcConsumer mockMvcConsumer) {
		this.contextRunner.run((context) -> {
			MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.defaultRequest(post("/graphql").contentType(MediaType.APPLICATION_GRAPHQL)
					.accept(MediaType.APPLICATION_GRAPHQL))
				.build();
			mockMvcConsumer.accept(mockMvc);
		});
	}

	private interface MockMvcConsumer {

		void accept(MockMvc mockMvc) throws Exception;

	}

	@Configuration(proxyBeanMethods = false)
	static class DataFetchersConfiguration {

		@Bean
		RuntimeWiringConfigurer bookDataFetcher() {
			return (builder) -> builder.type(TypeRuntimeWiring.newTypeWiring("Query")
				.dataFetcher("bookById", GraphQlTestDataFetchers.getBookByIdDataFetcher()));
		}

	}

	@Configuration(proxyBeanMethods = false)
	static class CustomWebInterceptor {

		@Bean
		WebGraphQlInterceptor customWebGraphQlInterceptor() {
			return (webInput, interceptorChain) -> interceptorChain.next(webInput)
				.doOnNext((output) -> output.getResponseHeaders().add("X-Custom-Header", "42"));
		}

	}

	@Configuration
	static class CustomRouterFunctions {

		@Bean
		@Order(-1)
		RouterFunction<?> before() {
			return (r) -> null;
		}

		@Bean
		@Order(1)
		RouterFunction<?> after() {
			return (r) -> null;
		}

	}

}
