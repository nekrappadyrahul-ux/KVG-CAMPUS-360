# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into a new session if needed (active workspace: `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT recreate the project or overwrite completed Phase 0–3 work.
2. First read AI_PROGRESS_HANDOFF.md, PROJECT_PROGRESS.md, IMPLEMENTATION_CHECKLIST.md, SYSTEM_ARCHITECTURE.md, DATABASE_SCHEMA.md, TECHNICAL_DECISIONS.md, and BUGS_AND_FIXES.md.
3. Verify JDK 21 (Temurin), Maven 3.10.3, Docker MySQL (`kvg-campus-360-mysql` healthy), load `.env` without printing secrets, and run `mvn -pl backend test` to confirm Phases 1–3 pass (16/16 tests).
4. Resume directly at PHASE 4 (Student Management, Guardians, Admissions & Mentoring):
   - Inspect `backend/src/main/resources/db/migration/V1__baseline_schema.sql` lines 530–680 (`students`, `guardians`, `student_guardians`, `admissions`, `enrolments`, `student_documents`, `student_status_history`, `mentor_assignments`).
   - Implement `student/` entities, repositories, DTOs, services, controllers, and unit + MySQL integration tests verifying student/parent/mentor IDOR prevention.
5. Continue sequentially through Phase 17, running tests, updating living docs + AI_PROGRESS_HANDOFF.md, and committing after every completed phase.
```
