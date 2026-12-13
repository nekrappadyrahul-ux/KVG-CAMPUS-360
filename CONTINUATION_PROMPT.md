# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into a new session if needed (active workspace: `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT recreate the project or overwrite completed Phase 0–5 work.
2. First read AI_PROGRESS_HANDOFF.md, PROJECT_PROGRESS.md, IMPLEMENTATION_CHECKLIST.md, SYSTEM_ARCHITECTURE.md, DATABASE_SCHEMA.md, TECHNICAL_DECISIONS.md, and BUGS_AND_FIXES.md.
3. Verify JDK 21 (Temurin), Maven 3.10.3, Docker MySQL (`kvg-campus-360-mysql` healthy), load `.env` without printing secrets, and run `mvn -pl backend test` to confirm Phases 1–5 pass (23/23 tests).
4. Resume directly at PHASE 6 (Timetable & Attendance Management):
   - Inspect `backend/src/main/resources/db/migration/V1__baseline_schema.sql` lines 445–540 and 717–790.
   - Implement timetable clash detection, `courses`/`subjects`/`subject_allocations` needed for sessions, session-based attendance marking, correction requests & HOD approval workflow, and Phase 6 unit + MySQL integration tests.
5. Continue sequentially through Phase 17, running tests, updating living docs + AI_PROGRESS_HANDOFF.md, and committing after every completed phase.
```
