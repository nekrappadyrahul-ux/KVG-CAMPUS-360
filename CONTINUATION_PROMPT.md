# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into your new Google/Antigravity session after switching accounts (and set `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360` as your active workspace):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT start from scratch or recreate existing files unless fixing a verified bug.
2. First, read these living project files in full before writing any code:
   - PROJECT_PROGRESS.md
   - IMPLEMENTATION_CHECKLIST.md
   - SYSTEM_ARCHITECTURE.md
   - DATABASE_SCHEMA.md
   - TECHNICAL_DECISIONS.md
   - BUGS_AND_FIXES.md
3. Check host prerequisites (Maven `mvn`, JDK 21 LTS / `JAVA_HOME`, and Docker/MySQL 8). If Maven or MySQL/Docker is missing/stopped, tell me the exact quick command to start/install it or verify if it's ready, then proceed.
4. Resume from the exact stopping point documented in PROJECT_PROGRESS.md:
   - Phase 0 (Maven multi-module POMs, application.yml, docker-compose.yml, .env.example, Flyway V1__baseline_schema.sql with 79 tables, Flyway V2__seed_core_rbac_and_kvg_institution.sql, and full documentation) is COMPLETE.
   - Begin directly at PHASE 1: Backend Core, Security, JWT Auth with Refresh-Token Rotation, RBAC/Scope Authorization, Identity JPA Entities/Repositories, GlobalExceptionHandler, Audit Logging Service, and Phase 1 Unit + Integration Tests.
5. Follow the strict vertical-slice execution plan (Phase 1 -> Phase 17):
   - Implement each phase end-to-end (entities, repositories, DTOs, services, controllers, tests, and Vaadin/JavaFX integration where applicable), run `mvn test` after each phase, fix all errors, and update PROJECT_PROGRESS.md, IMPLEMENTATION_CHECKLIST.md, and BUGS_AND_FIXES.md after every completed phase so no progress is ever lost.
6. Non-negotiable standards:
   - Java 21, Spring Boot 3.4.x, Spring Security, JPA/Hibernate, MySQL 8, Flyway, Vaadin 24 (`web-app/`), JavaFX 21 (`desktop-app/`), shared `backend/` business logic and security context (never trust client-supplied user/role/student/department IDs).
   - Never hardcode demo passwords in production migrations, never invent unverified VTU rules (honor `verification_status`), and never skip tests or leave TODO placeholders.
```
