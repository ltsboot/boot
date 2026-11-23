# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/JarEntriesStream.java | New (upstream-identical, Java 8 adapted): iterates the signed-jar stream and verifies each entry's content matches the central-directory entry | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/JarFileEntries.java | `getCertification` attributes certificates only to entries whose content matches (replaces name-only lookup) | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/ZipInflaterInputStream.java | Constructor accepting a shared `Inflater` (not ended on close) | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/test/java/org/springframework/boot/loader/jar/JarFileTests.java | Regression test `mismatchedStreamEntriesThrowsException` | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/test/resources/jars/mismatch.jar | Upstream test jar (Apache-2.0) with mismatching signed/unsigned content | CVE-2024-38807 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequest.java | `EndpointRequest.to(...)` ignores endpoints without a mapped path, returns an empty matcher when no matchers remain, rejects null path parts | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequest.java | Same fix for the reactive matcher (null paths filtered, empty matcher fallback) | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator/src/main/java/org/springframework/boot/actuate/endpoint/web/servlet/AbstractWebMvcEndpointHandlerMapping.java | add protected registerCatchAllMapping(HttpStatus) + CatchAllHandler | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator/src/main/java/org/springframework/boot/actuate/endpoint/web/reactive/AbstractWebFluxEndpointHandlerMapping.java | add protected registerCatchAllMapping(HttpStatus) + CatchAllHandler | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/servlet/CloudFoundryWebEndpointServletHandlerMapping.java | register catch-all 403 mapping in initHandlerMethods | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/reactive/CloudFoundryWebFluxEndpointHandlerMapping.java | register catch-all 403 mapping in initHandlerMethods | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/servlet/CloudFoundryActuatorAutoConfiguration.java | ignore all of BASE_PATH/** in WebSecurityCustomizer | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/reactive/ReactiveCloudFoundryActuatorAutoConfiguration.java | ignore all of BASE_PATH/** in WebFilterChain post-processor | CVE-2026-22733 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/reactive/CloudFoundryWebFluxEndpointIntegrationTests.java, spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/reactive/ReactiveCloudFoundryActuatorAutoConfigurationTests.java, spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/servlet/CloudFoundryActuatorAutoConfigurationTests.java, spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/cloudfoundry/servlet/CloudFoundryMvcWebEndpointIntegrationTests.java | Regression test / updated expectations for the Cloud Foundry catch-all | CVE-2026-22733 |
| spring-boot-project/spring-boot-devtools/src/main/java/org/springframework/boot/devtools/remote/server/HttpHeaderAccessManager.java | Compare the remote DevTools secret in constant time (`MessageDigest.isEqual` on UTF-8 bytes), null-safe | CVE-2026-40972 |
| spring-boot-project/spring-boot-devtools/src/test/java/org/springframework/boot/devtools/remote/server/HttpHeaderAccessManagerTests.java | Regression tests for secret comparison | CVE-2026-40972 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/system/ApplicationTemp.java | Verify an existing application temp directory is a real directory (no symlink), has owner-only permissions (POSIX) and is owned by the current user | CVE-2026-40973 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/system/ApplicationTempTests.java | Regression tests for wrong permissions and symlink at the temp directory location | CVE-2026-40973 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/jms/artemis/ArtemisEmbeddedConfigurationFactory.java | Default embedded Artemis data directory is `new ApplicationTemp().getDir("artemis-data")` instead of the predictable `<java.io.tmpdir>/artemis-data` | CVE-2026-41001 |
| spring-boot-project/spring-boot-autoconfigure/src/test/java/org/springframework/boot/autoconfigure/jms/artemis/ArtemisEmbeddedConfigurationFactoryTests.java | Regression tests: default data directory under ApplicationTemp; explicit `spring.artemis.embedded.data-directory` unchanged | CVE-2026-41001 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/web/embedded/tomcat/TomcatServletWebServerFactory.java | `LoaderHidingWebResourceSet` exposes `getAllowLinking()`/`setAllowLinking(boolean)` (reflective delegation, no `@Override`) so the binary also works on Tomcat 9.0.105+, where `WebResourceSet` declares them | T-4.5.1 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/web/embedded/tomcat/TomcatServletWebServerFactoryTests.java | Regression test `loaderHidingWebResourceSetExposesAllowLinking` (passes on Tomcat 9.0.83 and 9.0.105+) | T-4.5.1 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/env/RandomValuePropertySource.java | Backing `Random` is now `java.security.SecureRandom` (was `java.util.Random`), so `${random.value}`/`${random.string}` and `random.int`/`random.long` (incl. ranges) are no longer predictable | CVE-2026-40975 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/env/RandomValuePropertySourceTests.java | Regression test `sourceIsCryptographicallyStrongRandom` + hex format test for `random.string` | CVE-2026-40975 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/logging/log4j2/SpringBootPropertySource.java | Implements `getPropertyNames()` (no `@Override`), the default method Log4j2 2.18+ added to `PropertySource`, so the source reports its property names on Log4j2 2.25.x | T-4.5.14 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/logging/log4j2/SpringBootPropertySourceTests.java | Regression test `propertyNamesContainShutdownHookProperty` (passes on Log4j2 2.17.2 and 2.25.5) | T-4.5.14 |
| spring-boot-project/spring-boot-autoconfigure/build.gradle | Test task excludes the Thymeleaf autoconfigure tests (2 classes, 44 tests) and `WelcomePageIntegrationTests` (9 tests, 2 of which fail at `SpringTemplateEngine` initialization): Thymeleaf cannot parse the 4-part fork versions. External incompatibility, documented in ADR-008 §3; re-enable with the thymeleaf-fork decision (T-REL-2) | ADR-008 |
| buildSrc/build.gradle | `repositories` gains `mavenLocal()` (kept last): buildSrc imports `spring-framework-bom` `${springFrameworkVersion}` (= the fork version), which is not on Maven Central; the portfolio builds are published to the local Maven repository before Boot | ADR-008 |
| build.gradle | `allprojects` `repositories` gains `mavenLocal()` (kept last): the fork's compile classpath resolves the fork portfolio (`X.Y.Z.N`), which exists only in the local Maven repository at build time | ADR-008 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/system/ApplicationPid.java | `write(File)` no longer follows symlinks: `Files.write(path, bytes, TRUNCATE_EXISTING, CREATE, NOFOLLOW_LINKS)` instead of `FileWriter`; existence and permission checks use `NOFOLLOW_LINKS` | CVE-2026-40977 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/system/ApplicationPidTests.java | Regression tests: symlink (dangling and existing target) at the PID file location is not followed; overwrite of an existing PID file | CVE-2026-40977 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/cassandra/CassandraAutoConfiguration.java | With `spring.data.cassandra.ssl=true`, uses `new ProgrammaticSslEngineFactory(SSLContext.getDefault(), null, properties.isSslHostnameVerification())` instead of `withSslContext(...)` (which disabled hostname validation) | CVE-2026-40974 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/cassandra/CassandraProperties.java | New `spring.data.cassandra.ssl-hostname-verification` (default `true`), see ADR-011 | CVE-2026-40974 |
| spring-boot-project/spring-boot-autoconfigure/src/test/java/org/springframework/boot/autoconfigure/cassandra/CassandraAutoConfigurationTests.java | Regression tests: hostname validation on by default with SSL, opt-out honoured, no SSL factory without SSL | CVE-2026-40974 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/metrics/jersey/JerseyServerMetricsAutoConfiguration.java | Jersey server metrics wrap the `JerseyTagsProvider` (default or user bean) in a private decorator that replaces a non-standard `method` tag value (anything but GET, HEAD, POST, PUT, DELETE, CONNECT, OPTIONS, TRACE, PATCH; case-sensitive) with `UNKNOWN`, as upstream Micrometer 1.15.12/1.16.6 does in `JerseyTags.method` | CVE-2026-40984 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/metrics/jersey/JerseyServerMetricsAutoConfigurationTests.java | Regression tests: arbitrary request methods on an unmapped path are timed under a single `method=UNKNOWN` timer, with the default and with a custom tags provider | CVE-2026-40984 |
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/json/YamlJsonParser.java | `TypeLimitedConstructor` calls `Constructor(new LoaderOptions())` instead of the no-arg `Constructor()` removed in SnakeYAML 2.x; same defaults and the same `List`/`Map` type restriction on 1.33 | T-6.2.B3 (CVE-2022-1471 readiness, ADR-013 §5) |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/json/YamlJsonParserSnakeYaml20Tests.java | New: runs `YamlJsonParserTests` against SnakeYAML 2.0 (`@ClassPathOverrides`, upstream pattern of `YamlPropertySourceLoaderSnakeYaml20Tests`) | T-6.2.B3 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/graphql/servlet/GraphQlWebMvcAutoConfiguration.java | `graphQlWebSocketMapping` puts an `OriginHandshakeInterceptor` (origins and origin patterns from `spring.graphql.cors.*`, same-origin only when unset) ahead of the GraphQL handshake interceptors | CVE-2026-41700 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/graphql/reactive/GraphQlWebFluxAutoConfiguration.java | `graphQlWebSocketEndpoint` mapping gets a CORS configuration for the WebSocket path (origins and origin patterns from `spring.graphql.cors.*`, same-origin only when unset), so cross-origin handshakes are rejected with 403 | CVE-2026-41700 |
| spring-boot-project/spring-boot-autoconfigure/src/test/java/org/springframework/boot/autoconfigure/graphql/servlet/GraphQlWebMvcAutoConfigurationTests.java, spring-boot-project/spring-boot-autoconfigure/src/test/java/org/springframework/boot/autoconfigure/graphql/reactive/GraphQlWebFluxAutoConfigurationTests.java | Regression tests: cross-origin handshake rejected by default, same-origin accepted, allowed origin and origin pattern accepted | CVE-2026-41700 |
| spring-boot-project/spring-boot-docs/src/docs/asciidoc/web/spring-graphql.adoc | Documents the same-origin default of the GraphQL WebSocket handshake | CVE-2026-41700 |

### Behaviour changes

- **CVE-2024-38807**: `JarEntry.getCodeSigners()`/`getCertificates()` on loader jar entries throw `IllegalStateException` ("Content mismatch when reading security info ...") if the signed stream content differs from the entry content.

- **CVE-2025-22235**: `EndpointRequest.to(...)` for a disabled or non-exposed endpoint no longer produces a `null/**` matcher; it matches nothing.

- **CVE-2026-22733**: on Cloud Foundry, any unknown path under `/cloudfoundryapplication/**` now returns HTTP 403 and is no longer delegated to other handler mappings or Spring Security chains.

- **CVE-2026-40972**: the remote DevTools secret is now compared in constant time. Matching semantics are unchanged.
  Remote DevTools (`spring.devtools.remote.secret`) must never be enabled in production: it allows uploading and
  executing code in the remote application, and the secret is its only protection.

- **CVE-2026-40973**: `ApplicationTemp.getDir()` / `getDir(String)` now throw `IllegalStateException` when the directory already exists with permissions other than `rwx------`, is not owned by the current user, or is a symlink/non-directory. Existing 0755 directories left by older versions must be removed or fixed.

- **CVE-2026-41001**: the default data directory of the embedded Artemis broker (used when `spring.artemis.embedded.data-directory` is not set) moves from `<java.io.tmpdir>/artemis-data` to `<ApplicationTemp dir>/artemis-data` (`<java.io.tmpdir>/<hash>/artemis-data`, owner-only). Persistent embedded Artemis data (`spring.artemis.embedded.persistent=true`) in the old location is NOT migrated; set `spring.artemis.embedded.data-directory` explicitly or move the data manually. Ordering: this change depends on CVE-2026-40973 (ApplicationTemp hardening) and must be merged after it.

- **CVE-2026-40975**: `RandomValuePropertySource` (`${random.*}`) now draws from `SecureRandom` instead of `java.util.Random`. Output formats and ranges are unchanged; generation may be marginally slower and cannot be seeded. `${random.uuid}` already used `UUID.randomUUID()` (secure).
- **CVE-2026-40977**: `ApplicationPid.write(File)` (used by `ApplicationPidFileWriter`) now throws an `IOException` (`FileSystemException`) when the PID file path is a symbolic link, instead of writing through it; the link and its target are left untouched. Regular files are overwritten as before.
- **CVE-2026-40974**: with `spring.data.cassandra.ssl=true`, the Cassandra driver now verifies the server host name against its certificate (previously only the chain was validated). Servers whose certificate does not match the contact point (self-signed, missing SAN, IP contact points without IP SAN) fail the TLS handshake. Fix the certificate, or opt out with the new property `spring.data.cassandra.ssl-hostname-verification=false` (restores the vulnerable behaviour). See ADR-011.
- **CVE-2026-40984**: Jersey server metrics (`http.server.requests` timers and `@Timed(longTask = true)` long-task timers) now tag any non-standard or non-uppercase request method (e.g. `FOO123`, `get`) as `method=UNKNOWN` instead of the raw value. This also applies to tags produced by a user-defined `JerseyTagsProvider` bean under the `method` key. Spring MVC and WebFlux metrics already behaved this way and are unchanged.
- **CVE-2026-41700**: the GraphQL WebSocket endpoint (`spring.graphql.websocket.path`, Spring MVC and WebFlux) now rejects cross-origin handshakes with HTTP 403. Only same-origin handshakes are accepted unless the origin is listed in `spring.graphql.cors.allowed-origins` or matches `spring.graphql.cors.allowed-origin-patterns` (the same keys as the HTTP endpoint; no new property, as in upstream Spring Boot 3.5.x `9a3cd2b4e7d`). The other `spring.graphql.cors.*` keys (methods, headers, credentials) do not apply to the handshake. Browser clients served from another origin must be added to those keys; behind a reverse proxy set `server.forward-headers-strategy` so that the same-origin check sees the public host. Non-browser clients that send no `Origin` header are not affected. The `@Bean` methods `GraphQlWebMvcAutoConfiguration.WebSocketConfiguration#graphQlWebSocketMapping` and `GraphQlWebFluxAutoConfiguration.WebSocketConfiguration#graphQlWebSocketEndpoint` gain a `GraphQlCorsProperties` parameter (as upstream did in a 3.5.x patch release); code that calls them directly must pass it.

### Other notes

Migration note (CVE-2026-40973): if the application fails at startup with `IllegalStateException` about the application temp directory (wrong permissions, owner or a symlink at `<java.io.tmpdir>/<hash>`), delete that directory or set `server.servlet.session.store-dir` to an owner-only directory. Directories created by Boot 2.7.x are already `rwx------` and are not affected; typical triggers are a changed uid on a persistent `/tmp` (containers, sudo) or two OS users running the same app on one host.

Behaviour changes (CVE-2026-41001): the default data directory of the embedded Artemis broker (used when `spring.artemis.embedded.data-directory` is not set) moves from `<java.io.tmpdir>/artemis-data` to `<ApplicationTemp dir>/artemis-data` (`<java.io.tmpdir>/<hash>/artemis-data`, owner-only). Persistent embedded Artemis data (`spring.artemis.embedded.persistent=true`) in the old location is NOT migrated; set `spring.artemis.embedded.data-directory` explicitly or move the data manually. Ordering: this change depends on CVE-2026-40973 (ApplicationTemp hardening) and must be merged after it.

### Managed dependency upgrades (T-REL-1, ADR-008)

| Managed dependency | 2.7.18 | 2.7.18.1 | Reason |
|---|---|---|---|
| Spring Framework (`springFrameworkVersion` property and BOM) | 5.3.31 | 5.3.39.1 | ADR-003 (8 advisories fixed); 5.3.31 was also hardcoded for Gradle consumers (T-7.3 finding) |
| Spring Security (BOM) | 5.7.11 | 5.7.14.1 | ADR-003 (4 advisories fixed/partial); same hardcoding issue |
| Reactor BOM | 2020.0.38 | 2020.0.47 | ADR-003 (pairs with Framework 5.3.39) |
| Netty BOM | 4.1.101.Final | 4.1.141.Final | Required companion bump: reactor-netty 1.0.48 (managed by Reactor 2020.0.47) and Framework 5.3.39 are built against netty 4.1.112+; with 4.1.101 every WebClient/WebSocket connection fails at TCP connect (`StacklessClosedChannelException` from `TransportConnector.doConnect`). 4.1.141.Final also carries the netty CVE fixes (ADR-004) |

Behaviour notes:

- Consuming applications now resolve Spring Framework 5.3.39.1, Spring Security 5.7.14.1, Reactor 2020.0.47
  (reactor-netty 1.0.48) and Netty 4.1.141.Final from the Boot BOM alone; the lts-bom override (T-4.3) is not
  required for these.
- **Known external incompatibility (ADR-008 §3):** applications using Thymeleaf cannot run with the fork yet.
  Thymeleaf's `VersionUtils.parseVersion` (all versions, incl. 3.0.15 and 3.1.7; upstream archived) rejects the
  4-part versions 5.3.39.1/5.7.14.1 and `SpringTemplateEngine` fails to initialize
  (`ExceptionInInitializerError`). **Documented limitation (decided 2026-11-19):** Thymeleaf applications must
  stay on the original Spring versions; a targeted thymeleaf fork (ADR-008 §3 option 1) is deferred until a
  consumer needs it. See the adoption guide. Meanwhile the affected autoconfigure tests are **excluded from the
  fork's test task** (see the changed-files table above) so the module suite stays green; the excluded set is
  recorded in the workspace at `state/baselines/boot27-lts.thymeleaf-adr008-known-failures.txt`.
