# ltsboot changes

## 2.7.18.1 (unreleased)

All files changed relative to the base tag are listed here.

| File | Change | CVE/Issue |
|---|---|---|
| spring-boot-project/spring-boot/src/main/java/org/springframework/boot/system/ApplicationTemp.java | Verify an existing application temp directory is a real directory (no symlink), has owner-only permissions (POSIX) and is owned by the current user | CVE-2026-40973 |
| spring-boot-project/spring-boot/src/test/java/org/springframework/boot/system/ApplicationTempTests.java | Regression tests for wrong permissions and symlink at the temp directory location | CVE-2026-40973 |

Behaviour changes (CVE-2026-40973): `ApplicationTemp.getDir()` / `getDir(String)` now throw `IllegalStateException` when the directory already exists with permissions other than `rwx------`, is not owned by the current user, or is a symlink/non-directory. Existing 0755 directories left by older versions must be removed or fixed.

Migration note (CVE-2026-40973): if the application fails at startup with `IllegalStateException` about the application temp directory (wrong permissions, owner or a symlink at `<java.io.tmpdir>/<hash>`), delete that directory or set `server.servlet.session.store-dir` to an owner-only directory. Directories created by Boot 2.7.x are already `rwx------` and are not affected; typical triggers are a changed uid on a persistent `/tmp` (containers, sudo) or two OS users running the same app on one host.
