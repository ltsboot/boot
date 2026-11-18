# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/system/ApplicationTemp.java | Verify an existing application temp directory is a real directory (no symlink), has owner-only permissions (POSIX) and is owned by the current user | CVE-2026-40973 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/system/ApplicationTempTests.java | Regression tests for wrong permissions and symlink at the temp directory location | CVE-2026-40973 |
| spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/jms/artemis/ArtemisEmbeddedConfigurationFactory.java | Default embedded Artemis data directory is `new ApplicationTemp().getDir("artemis-data")` instead of the predictable `<java.io.tmpdir>/artemis-data` | CVE-2026-41001 |
| spring-boot-project/spring-boot-autoconfigure/src/test/java/org/springframework/boot/autoconfigure/jms/artemis/ArtemisEmbeddedConfigurationFactoryTests.java | Regression tests: default data directory under ApplicationTemp; explicit `spring.artemis.embedded.data-directory` unchanged | CVE-2026-41001 |

Behaviour changes (CVE-2026-40973): `ApplicationTemp.getDir()` / `getDir(String)` now throw `IllegalStateException` when the directory already exists with permissions other than `rwx------`, is not owned by the current user, or is a symlink/non-directory. Existing 0755 directories left by older versions must be removed or fixed.

Migration note (CVE-2026-40973): if the application fails at startup with `IllegalStateException` about the application temp directory (wrong permissions, owner or a symlink at `<java.io.tmpdir>/<hash>`), delete that directory or set `server.servlet.session.store-dir` to an owner-only directory. Directories created by Boot 2.7.x are already `rwx------` and are not affected; typical triggers are a changed uid on a persistent `/tmp` (containers, sudo) or two OS users running the same app on one host.

Behaviour changes (CVE-2026-41001): the default data directory of the embedded Artemis broker (used when `spring.artemis.embedded.data-directory` is not set) moves from `<java.io.tmpdir>/artemis-data` to `<ApplicationTemp dir>/artemis-data` (`<java.io.tmpdir>/<hash>/artemis-data`, owner-only). Persistent embedded Artemis data (`spring.artemis.embedded.persistent=true`) in the old location is NOT migrated; set `spring.artemis.embedded.data-directory` explicitly or move the data manually. Ordering: this change depends on CVE-2026-40973 (ApplicationTemp hardening) and must be merged after it.
