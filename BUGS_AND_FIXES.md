# BUGS, BLOCKERS & ENVIRONMENT NOTES — KVG CAMPUS 360

## Resolved Environment Setup Items (2026-12-13)
1. **Maven & JDK 21 LTS Installed by User:**
   - Eclipse Temurin JDK `21.0.13.1+2-LTS` (`JAVA_HOME`) and Apache Maven `3.10.3` are installed and verified working.
   - *Shell Note:* Any persistent background agent shell started prior to the Windows User PATH update may need `$env:JAVA_HOME` and `C:\Users\nekra\tools\apache-maven-3.10.3\bin` prepended in-session.
2. **MySQL 8 Docker Container Running:**
   - Local `.env` generated safely from `deployment/environment-examples/.env.example` (gitignored).
   - `kvg-campus-360-mysql` (`mysql:8.0.41`) is up and `healthy` on port `3306`.

## Resolved Code Bugs
1. **Spring Transaction `UnexpectedRollbackException` on Refresh Token Replay Detection (Phase 1)**
   - **Symptom:** `AuthIntegrationTest` returned HTTP `500 INTERNAL_ERROR` (`UnexpectedRollbackException`) instead of `401 REFRESH_TOKEN_REVOKED` when replaying a rotated refresh token.
   - **Root Cause:** `AuthService.refresh(...)` had `@Transactional(noRollbackFor = ApiException.class)`, whereas `RefreshTokenService.rotate(...)` had plain `@Transactional`, marking the shared transaction `rollbackOnly` before propagating `ApiException`.
   - **Fix:** Added `@Transactional(noRollbackFor = ApiException.class)` to `RefreshTokenService.rotate(...)` so family revocation and security audit persistence commit cleanly while returning HTTP `401`. Verified passing (`7/7` tests green).

2. **Spring Data `PageImpl` Serialization Warning**
   - **Symptom:** Spring Boot logged a warning when serializing `Page<AuditLog>` directly in `AuditController`.
   - **Fix:** Added `@EnableSpringDataWebSupport(pageSerializationMode = PageSerializationMode.VIA_DTO)` on `KvgCampusBackendApplication`.

3. **MySQL `JSON` Column Validation Failure in `AttendanceService` Audit Logs (Phase 6)**
   - **Symptom:** `POST /api/v1/attendance/corrections` returned HTTP `500` when passing bare enum strings (`"ABSENT"`) into `audit_logs.previous_value_json` / `new_value_json`.
   - **Fix:** Wrapped scalar status strings as valid JSON string literals (`"\"" + status + "\""`). Verified passing (`24/24` tests green).

## Remaining Notes / Non-Blocking Warnings
- **Mockito Dynamic Agent Warning on JDK 21:** `surefire` logs a standard JDK 21 notice about `byte-buddy-agent` dynamic self-attachment when running tests. Can optionally be silenced later in `maven-surefire-plugin` `<argLine>` with `-XX:+EnableDynamicAgentLoading` or `-javaagent`.
- **Tests Require `.env` Loaded into Process Env + Running MySQL Container:** Remember to load `.env` variables into the PowerShell process before running `mvn -pl backend test` (or configure an isolated `test` profile / Testcontainers setup in CI).
