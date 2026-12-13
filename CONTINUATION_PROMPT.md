# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into a new session if needed (active workspace: `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT recreate the project or overwrite completed Phase 0, Phase 1, or Phase 2 work.
2. First read PROJECT_PROGRESS.md, IMPLEMENTATION_CHECKLIST.md, SYSTEM_ARCHITECTURE.md, DATABASE_SCHEMA.md, TECHNICAL_DECISIONS.md, and BUGS_AND_FIXES.md.
3. Verify JDK 21 (Temurin), Maven 3.10.3, Docker MySQL (`kvg-campus-360-mysql` healthy), and load `.env` without printing secrets; run `mvn -pl backend test` to confirm Phases 1–2 pass.
4. Resume directly at PHASE 3 (Staff Management, Org Hierarchy, HOD Appointments & Transfers):
   - Inspect `backend/src/main/resources/db/migration/V1__baseline_schema.sql` lines 260–425 (`designations`, `employees`, `staff_profiles`, `employment_records`, `reporting_relationships`, `department_assignments`, `staff_transfers`, `staff_appointments`, `hod_appointments`, `staff_documents`).
   - Implement `staff/` entities, repositories, DTOs, services, controllers, and unit + MySQL integration tests verifying department isolation and the database-enforced single active HOD invariant.
5. Continue sequentially through Phase 17, running tests, updating living docs, and committing after every completed phase.
```
