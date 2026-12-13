# CONTINUATION PROMPT FOR NEXT ACCOUNT SESSION

Copy and paste the prompt below into your next Antigravity session to resume KVG CAMPUS 360 cleanly from Phase 15 without repeating any completed work:

---

Continue building **KVG CAMPUS 360** in the existing workspace:
`C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`

### NON-NEGOTIABLE RULES
1. Do NOT recreate the project or overwrite Phases 0–14. All Phases 0–14 are already implemented, tested (`31/31` backend tests passing), and committed on branch `master`.
2. Keep `ddl-auto: validate` and existing Flyway migrations `V1`–`V4` untouched (add `V5__...` only if new tables/columns are needed).
3. Never print, log, or commit `.env` secrets.

### FIRST ACTIONS
1. Read `AI_PROGRESS_HANDOFF.md`, `PROJECT_PROGRESS.md`, and `IMPLEMENTATION_CHECKLIST.md`.
2. Verify `git status --short --branch`, `git log -5 --oneline`, Docker container `kvg-campus-360-mysql` health, and run `mvn -pl backend test` from the project root (loading `.env` into process env and setting `JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` and Maven `3.10.3` on `PATH`).

### RESUME DIRECTLY AT PHASE 15 -> 16 -> 17
1. **Phase 15 (Backend Finalization):**
   - Implement `service_requests` & `grievances` (matching `V1__baseline_schema.sql` lines 1549–1572) with restricted access for sensitive grievances.
   - Implement `DashboardController` (real DB metrics for Admin/Principal/HOD/Faculty/Mentor/Student/Parent), permission-aware `GlobalSearchController`, and `SystemAdminController` (health + backup status).
   - Add integration tests, verify `mvn -pl backend test` passes, and commit Phase 15.
2. **Phase 16 (Web & Desktop Clients):**
   - Implement `web-app/` (Vaadin 24.6.5 Java ERP UI consuming `backend/` REST APIs: login, navy/white/blue AppLayout, role-based dashboards, and management views for all core modules).
   - Implement `desktop-app/` (JavaFX 21.0.6 Windows desktop client consuming the same `backend/` REST APIs so changes in web and desktop stay synchronized).
3. **Phase 17 (Final QA, Security Audit & Delivery):**
   - Run `mvn clean verify` across all modules, fix any compilation/runtime/test issues, update all living docs (`PROJECT_PROGRESS.md`, `IMPLEMENTATION_CHECKLIST.md`, `README.md`), and verify Scenarios 1–24.
