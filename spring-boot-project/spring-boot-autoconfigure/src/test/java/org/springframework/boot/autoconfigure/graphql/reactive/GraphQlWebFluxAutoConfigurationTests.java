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

package org.springframework.boot.autoconfigure.graphql.reactive;

import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import graphql.schema.idl.TypeRuntimeWiring;
import org.junit.jupiter.api.Test;

import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.graphql.GraphQlAutoConfiguration;
import org.springframework.boot.autoconfigure.graphql.GraphQlTestDataFetchers;
import org.springframework.boot.autoconfigure.http.codec.CodecsAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.reactive.HttpHandlerAutoConfiguration;
import org.springframework.boot.autoconfigure.web.reactive.WebFluxAutoConfiguration;
import org.springframework.boot.test.context.assertj.AssertableReactiveWebApplicationContext;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.webflux.GraphQlHttpHandler;
import org.springframework.graphql.server.webflux.GraphQlWebSocketHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.function.server.RouterFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;

/**
 * Tests for {@link GraphQlWebFluxAutoConfiguration}
 *
 * @author Brian Clozel
 */
class GraphQlWebFluxAutoConfigurationTests {

	private static final String BASE_URL = "https://spring.example.org/";

	private final ReactiveWebApplicationContextRunner contextRunner = new ReactiveWebApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(HttpHandlerAutoConfiguration.class, WebFluxAutoConfiguration.class,
				CodecsAutoConfiguration.class, JacksonAutoConfiguration.class, GraphQlAutoConfiguration.class,
				GraphQlWebFluxAutoConfiguration.class))
		.withUserConfiguration(DataFetchersConfiguration.class, CustomWebInterceptor.class)
		.withPropertyValues("spring.main.web-application-type=reactive", "spring.graphql.graphiql.enabled=true",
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
		testWithWebClient((client) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";
			client.post()
				.uri("/graphql")
				.bodyValue("{  \"query\": \"" + query + "\"}")
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.contentType("application/json")
				.expectBody()
				.jsonPath("data.bookById.name")
				.isEqualTo("GraphQL for beginners");
		});
	}

	@Test
	void httpGetQueryShouldBeSupported() {
		testWithWebClient((client) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";
			client.get()
				.uri("/graphql?query={query}", "{  \"query\": \"" + query + "\"}")
				.exchange()
				.expectStatus()
				.isEqualTo(HttpStatus.METHOD_NOT_ALLOWED)
				.expectHeader()
				.valueEquals("Allow", "POST");
		});
	}

	@Test
	void shouldRejectMissingQuery() {
		testWithWebClient(
				(client) -> client.post().uri("/graphql").bodyValue("{}").exchange().expectStatus().isBadRequest());
	}

	@Test
	void shouldRejectQueryWithInvalidJson() {
		testWithWebClient(
				(client) -> client.post().uri("/graphql").bodyValue(":)").exchange().expectStatus().isBadRequest());
	}

	@Test
	void shouldConfigureWebInterceptors() {
		testWithWebClient((client) -> {
			String query = "{ bookById(id: \\\"book-1\\\"){ id name pageCount author } }";

			client.post()
				.uri("/graphql")
				.bodyValue("{  \"query\": \"" + query + "\"}")
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.valueEquals("X-Custom-Header", "42");
		});
	}

	@Test
	void shouldExposeSchemaEndpoint() {
		testWithWebClient((client) -> client.get()
			.uri("/graphql/schema")
			.accept(MediaType.ALL)
			.exchange()
			.expectStatus()
			.isOk()
			.expectHeader()
			.contentType(MediaType.TEXT_PLAIN)
			.expectBody(String.class)
			.value(containsString("type Book")));
	}

	@Test
	void shouldExposeGraphiqlEndpoint() {
		testWithWebClient((client) -> {
			client.get()
				.uri("/graphiql")
				.exchange()
				.expectStatus()
				.is3xxRedirection()
				.expectHeader()
				.location("https://spring.example.org/graphiql?path=/graphql");
			client.get()
				.uri("/graphiql?path=/graphql")
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.contentType(MediaType.TEXT_HTML);
		});
	}

	@Test
	void graphiqlPageShouldPinVersionsAndRequireSubresourceIntegrity() {
		testWithWebClient((client) -> {
			String html = client.get()
				.uri("/graphiql?path=/graphql")
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.contentType(MediaType.TEXT_HTML)
				.expectBody(String.class)
				.returnResult()
				.getResponseBody();
			assertThat(html).isNotNull().doesNotContain("unpkg.com/react@16").doesNotContain("unpkg.com/graphiql/");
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
			try {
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
			}
			catch (Exception ex) {
				throw new AssertionError("Invalid importmap JSON", ex);
			}
		});
	}

	@Test
	void graphiqlPageShouldEnforceSameOriginUrls() {
		testWithWebClient((client) -> {
			String html = client.get()
				.uri("/graphiql?path=/graphql")
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isOk()
				.expectBody(String.class)
				.returnResult()
				.getResponseBody();
			assertThat(html).isNotNull()
				.doesNotContain("${location.host}${path}")
				.doesNotContain("${location.host}${wsPath}")
				.contains("new URL(path,")
				.contains("url.origin !== location.origin")
				.contains("new URL(wsPath,")
				.contains("subscriptionUrl.origin !== wsOrigin");
		});
	}

	@Test
	void graphiqlEndpointShouldRejectCrossOriginPathParameters() {
		testWithWebClient((client) -> {
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "@attacker.example/graphql")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "//attacker.example/graphql")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "https://attacker.example/graphql")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/\\attacker.example/graphql")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/graphql")
					.queryParam("wsPath", "@attacker.example/ws")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/graphql")
					.queryParam("wsPath", "//attacker.example/ws")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/graphql")
					.queryParam("wsPath", "wss://attacker.example/ws")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/graphql")
					.queryParam("path", "//attacker.example/graphql")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isBadRequest();
			client.get()
				.uri((uriBuilder) -> uriBuilder.path("/graphiql")
					.queryParam("path", "/app/graphql")
					.queryParam("wsPath", "/app/ws")
					.build())
				.accept(MediaType.ALL)
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.contentType(MediaType.TEXT_HTML);
		});
	}

	@Test
	void shouldSupportCors() {
		testWithWebClient((client) -> {
			String query = "{" + "  bookById(id: \\\"book-1\\\"){ " + "    id" + "    name" + "    pageCount"
					+ "    author" + "  }" + "}";
			client.post()
				.uri("/graphql")
				.bodyValue("{  \"query\": \"" + query + "\"}")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
				.header(HttpHeaders.ORIGIN, "https://example.com")
				.exchange()
				.expectStatus()
				.isOk()
				.expectHeader()
				.valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://example.com")
				.expectHeader()
				.valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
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
				MockServerWebExchange exchange = webSocketHandshake("https://attacker.example");
				Object handler = getWebSocketHandler(context, exchange);
				assertThat(handler).isNotInstanceOf(GraphQlWebSocketHandler.class);
				assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
			});
	}

	@Test
	void webSocketHandshakeShouldAcceptSameOriginRequestByDefault() {
		this.contextRunner
			.withPropertyValues("spring.graphql.websocket.path=/ws", "spring.graphql.cors.allowed-origins=")
			.run((context) -> {
				MockServerWebExchange exchange = webSocketHandshake("http://localhost");
				assertThat(getWebSocketHandler(context, exchange))
					.isSameAs(context.getBean(GraphQlWebSocketHandler.class));
				assertThat(exchange.getResponse().getStatusCode()).isNull();
			});
	}

	@Test
	void webSocketHandshakeShouldAcceptAllowedOrigin() {
		this.contextRunner.withPropertyValues("spring.graphql.websocket.path=/ws").run((context) -> {
			MockServerWebExchange exchange = webSocketHandshake("https://example.com");
			assertThat(getWebSocketHandler(context, exchange)).isSameAs(context.getBean(GraphQlWebSocketHandler.class));
			assertThat(exchange.getResponse().getStatusCode()).isNull();
		});
	}

	@Test
	void webSocketHandshakeShouldAcceptAllowedOriginPattern() {
		this.contextRunner
			.withPropertyValues("spring.graphql.websocket.path=/ws", "spring.graphql.cors.allowed-origins=",
					"spring.graphql.cors.allowed-origin-patterns=https://*.example.org")
			.run((context) -> {
				MockServerWebExchange allowed = webSocketHandshake("https://app.example.org");
				assertThat(getWebSocketHandler(context, allowed))
					.isSameAs(context.getBean(GraphQlWebSocketHandler.class));
				MockServerWebExchange rejected = webSocketHandshake("https://example.com");
				assertThat(getWebSocketHandler(context, rejected)).isNotInstanceOf(GraphQlWebSocketHandler.class);
				assertThat(rejected.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
			});
	}

	private MockServerWebExchange webSocketHandshake(String origin) {
		return MockServerWebExchange.from(MockServerHttpRequest.get("http://localhost/ws")
			.header(HttpHeaders.UPGRADE, "websocket")
			.header(HttpHeaders.CONNECTION, "Upgrade")
			.header(HttpHeaders.ORIGIN, origin));
	}

	private Object getWebSocketHandler(AssertableReactiveWebApplicationContext context,
			MockServerWebExchange exchange) {
		HandlerMapping mapping = context.getBean("graphQlWebSocketEndpoint", HandlerMapping.class);
		return mapping.getHandler(exchange).block();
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

	private void testWithWebClient(Consumer<WebTestClient> consumer) {
		this.contextRunner.run((context) -> {
			WebTestClient client = WebTestClient.bindToApplicationContext(context)
				.configureClient()
				.defaultHeaders((headers) -> {
					headers.setContentType(MediaType.APPLICATION_JSON);
					headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
				})
				.baseUrl(BASE_URL)
				.build();
			consumer.accept(client);
		});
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
