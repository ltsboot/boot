# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot-devtools/src/main/java/org/springframework/boot/devtools/remote/server/HttpHeaderAccessManager.java | Compare the remote DevTools secret in constant time (`MessageDigest.isEqual` on UTF-8 bytes), null-safe | CVE-2026-40972 |
| spring-boot-project/spring-boot-devtools/src/test/java/org/springframework/boot/devtools/remote/server/HttpHeaderAccessManagerTests.java | Regression tests for secret comparison | CVE-2026-40972 |

### Behaviour changes

- CVE-2026-40972: the remote DevTools secret is now compared in constant time. Matching semantics are unchanged.
  Remote DevTools (`spring.devtools.remote.secret`) must never be enabled in production: it allows uploading and
  executing code in the remote application, and the secret is its only protection.
