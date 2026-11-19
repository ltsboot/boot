# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/JarEntriesStream.java | New (upstream-identical, Java 8 adapted): iterates the signed-jar stream and verifies each entry's content matches the central-directory entry | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/JarFileEntries.java | `getCertification` attributes certificates only to entries whose content matches (replaces name-only lookup) | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/main/java/org/springframework/boot/loader/jar/ZipInflaterInputStream.java | Constructor accepting a shared `Inflater` (not ended on close) | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/test/java/org/springframework/boot/loader/jar/JarFileTests.java | Regression test `mismatchedStreamEntriesThrowsException` | CVE-2024-38807 |
| spring-boot-project/spring-boot-tools/spring-boot-loader/src/test/resources/jars/mismatch.jar | Upstream test jar (Apache-2.0) with mismatching signed/unsigned content | CVE-2024-38807 |

### Behaviour changes

- CVE-2024-38807: `JarEntry.getCodeSigners()`/`getCertificates()` on loader jar entries throw `IllegalStateException` ("Content mismatch when reading security info ...") if the signed stream content differs from the entry content.
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequest.java | `EndpointRequest.to(...)` ignores endpoints without a mapped path, returns an empty matcher when no matchers remain, rejects null path parts | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequest.java | Same fix for the reactive matcher (null paths filtered, empty matcher fallback) | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |

### Behaviour changes

- CVE-2025-22235: `EndpointRequest.to(...)` for a disabled or non-exposed endpoint no longer produces a `null/**` matcher; it matches nothing.
