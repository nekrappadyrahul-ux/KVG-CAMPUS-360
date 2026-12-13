# CONTINUATION PROMPT — KVG CAMPUS 360

Copy and paste the prompt block below into a new session if needed (active workspace: `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`):

---

```text
Continue developing KVG CAMPUS 360 in the existing workspace at:
C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360

CRITICAL RESUME RULES:
1. Do NOT recreate the project or overwrite completed Phase 0–4 work.
2. First read AI_PROGRESS_HANDOFF.md, PROJECT_PROGRESS.md, IMPLEMENTATION_CHECKLIST.md, SYSTEM_ARCHITECTURE.md, DATABASE_SCHEMA.md, TECHNICAL_DECISIONS.md, and BUGS_AND_FIXES.md.
3. Verify JDK 21 (Temurin), Maven 3.10.3, Docker MySQL (`kvg-campus-360-mysql` healthy), load `.env` without printing secrets, and run `mvn -pl backend test` to confirm Phases 1–4 pass (20/20 tests).
4. Resume directly at PHASE 5 (Announcements, Audience Targeting & Notifications):
   - Inspect `backend/src/main/resources/db/migration/V1__baseline_schema.sql` lines 910–1060 (`announcements`, `announcement_targets`, `announcement_recipients`, `announcement_revisions`, `notifications`, `notification_delivery_logs`, `parent_communications`).
   - Implement `communication/` entities, repositories, DTOs, services, controllers, and unit + MySQL integration tests verifying section-scoped announcements never leak across sections.
5. Continue sequentially through Phase 17, running tests, updating living docs + AI_PROGRESS_HANDOFF.md, and committing after every completed phase.
```
