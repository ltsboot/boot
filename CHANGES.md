# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequest.java | `EndpointRequest.to(...)` ignores endpoints without a mapped path, returns an empty matcher when no matchers remain, rejects null path parts | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/main/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequest.java | Same fix for the reactive matcher (null paths filtered, empty matcher fallback) | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/servlet/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |
| spring-boot-project/spring-boot-actuator-autoconfigure/src/test/java/org/springframework/boot/actuate/autoconfigure/security/reactive/EndpointRequestTests.java | Regression test for non-exposed endpoint | CVE-2025-22235 |

### Behaviour changes

- CVE-2025-22235: `EndpointRequest.to(...)` for a disabled or non-exposed endpoint no longer produces a `null/**` matcher; it matches nothing.
