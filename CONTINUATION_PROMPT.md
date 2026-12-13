# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into your new Google/Antigravity session after switching accounts (and set `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360` as your active workspace):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT recreate the project or overwrite completed Phase 0 or Phase 1 work.
2. First, read these living project files in full before writing any code:
   - PROJECT_PROGRESS.md
   - IMPLEMENTATION_CHECKLIST.md
   - SYSTEM_ARCHITECTURE.md
   - DATABASE_SCHEMA.md
   - TECHNICAL_DECISIONS.md
   - BUGS_AND_FIXES.md
3. Environment & Checkpoint Status (Already Verified):
   - JDK 21.0.13.1 (Temurin), Maven 3.10.3, Git, and Docker Desktop are installed.
   - Local `.env` exists (gitignored — NEVER print, read into chat, or commit it).
   - MySQL 8.0.41 container `kvg-campus-360-mysql` is configured via `docker-compose.yml` (verify it is running/healthy with `docker ps`; if stopped, run `docker compose --env-file .env up -d`).
   - Phase 0 (multi-module POMs, Flyway V1 + V2, configs, docs) AND Phase 1 (Flyway V3, Backend Spring Security, Argon2id, JWT + rotating SHA-256 refresh tokens with replay family revocation, 5-attempt lockout, AuditService/AuditController, ScopeSecurityService `@perm`, GlobalExceptionHandler, BootstrapAdminRunner, and 7 passing unit+MySQL integration tests) are COMPLETE and committed on `master`.
   - When running Maven tests in PowerShell, load `.env` into process env vars without printing values and ensure `JAVA_HOME` + `mvn` are in `PATH`, then run `mvn -pl backend test`.
4. Resume directly at PHASE 2 (College, Campuses, Departments, Offices, Programmes, Academic Years, Semesters, Sections, Classrooms & Laboratories):
   - Inspect `backend/src/main/resources/db/migration/V1__baseline_schema.sql` lines 65-205 so entities match column types/enums (`ddl-auto: validate` is active).
   - Implement `institution/` JPA entities, Spring Data repositories, validated DTOs, `@Transactional` services (with `AuditService` records and soft archive/restore for departments/programmes), thin REST controllers gated by `@perm.has(...)` / `@perm.canAccessDepartment(...)`, and Phase 2 unit + MySQL integration tests verifying Principal vs Registrar vs Super Admin separation and department scoping.
5. Continue vertical-slice execution sequentially through Phase 17:
   - Run tests after every phase, fix all errors, commit cleanly, and update `PROJECT_PROGRESS.md`, `IMPLEMENTATION_CHECKLIST.md`, and `BUGS_AND_FIXES.md` after each completed phase.
   - Keep `web-app/` (Vaadin 24) and `desktop-app/` (JavaFX 21) strictly consuming `backend/` REST services with zero duplicated business logic. Never invent unverified VTU rules (`verification_status = AWAITING_VERIFICATION`).
```
