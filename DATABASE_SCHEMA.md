# DATABASE SCHEMA — KVG CAMPUS 360

- **Engine:** MySQL 8.0+ (`InnoDB`, `utf8mb4`, `utf8mb4_unicode_ci`)
- **Migration Tool:** Flyway (`backend/src/main/resources/db/migration/`)
- **Current Migrations:**
  - `V1__baseline_schema.sql` — 79 normalized relational tables across 13 functional groups.
  - `V2__seed_core_rbac_and_kvg_institution.sql` — KVGCE Sullia base institution, 28 core roles, 31 core permissions, and 7 VTU schemes (2010–2025).
  - `V3__seed_role_permissions.sql` — Role-to-permission RBAC mappings across 18 active institutional/user roles (all 3 migrations verified against MySQL 8.0.41 + Hibernate `ddl-auto: validate`).

---

## Table Groups Summary (`V1__baseline_schema.sql`)

| Group | Tables | Key Constraints & Design Notes |
| :--- | :--- | :--- |
| **1. Identity & Access** | `users`, `roles`, `permissions`, `role_permissions`, `user_roles`, `refresh_tokens`, `login_sessions`, `password_reset_tokens` | Unique username/email; hashed refresh tokens with `family_id` for rotation reuse detection; scoped `user_roles` (`college_id`, `department_id`, `office_id`, `effective_from`/`to`). |
| **2. Institutional Structure** | `colleges`, `campuses`, `departments`, `offices`, `programmes`, `academic_years`, `semesters`, `sections`, `classrooms`, `laboratories` | Multi-college ready; KVGCE Sullia seeded in V2; configurable sections (`uk_section`) and soft archiving (`archived_at`). |
| **3. Staff & Hierarchy** | `designations`, `employees`, `staff_profiles`, `employment_records`, `reporting_relationships`, `department_assignments`, `staff_transfers`, `staff_appointments`, `hod_appointments`, `staff_documents` | Generated column lock `uk_one_active_hod_per_dept` on `hod_appointments` guarantees at most one active HOD per department at any time; historical transfers/reporting preserved. |
| **4. VTU Schemes & Academics** | `schemes`, `scheme_versions`, `regulations`, `courses`, `subjects`, `subject_credits`, `subject_allocations`, `prerequisites`, `course_equivalences`, `syllabus_versions` | `scheme_versions` tracks `verification_status` (`AWAITING_VERIFICATION`/`VERIFIED`), official source references, and formula config (`CGPA_TIMES_10` vs `CGPA_MINUS_0_75_TIMES_10`). |
| **5. Students & Mentoring** | `students`, `guardians`, `student_guardians`, `admissions`, `enrolments`, `student_documents`, `student_status_history`, `mentor_assignments` | Nullable unique `usn` until university assignment; multi-guardian support with granular consent/visibility flags; historical mentor assignments. |
| **6. Attendance** | `class_sessions`, `attendance_records`, `attendance_corrections`, `attendance_approvals` | Unique `(class_session_id, student_id)`; corrections require reason + separate `attendance_approvals` decision. |
| **7. Assessments & Results** | `assessments`, `assessment_components`, `marks`, `marks_history`, `grade_scales`, `grades`, `results`, `sgpa_records`, `cgpa_records` | Optimistic locking (`version`) on `marks` and `grades`; `marks_history` preserves every edit; `results` versioned by `(student_id, semester_id, result_version)` with JSON calculation breakdown. |
| **8. Examination & Backlogs** | `examination_sessions`, `exam_centres`, `exam_rooms`, `exam_registrations`, `seating_allocations`, `invigilators`, `hall_tickets`, `examination_attendance`, `backlog_records`, `reexam_records` | Distinguishes `FAILED_SEE`, `INSUFFICIENT_CIE`, `ATTENDANCE_SHORTAGE`, `ABSENT`; tracks multi-attempt re-exams. |
| **9. Communication & Reports** | `announcements`, `announcement_targets`, `announcement_recipients`, `announcement_revisions`, `notifications`, `notification_delivery_logs`, `parent_communications`, `report_cards`, `report_card_versions`, `report_documents`, `document_access_tokens` | Granular audience targeting (`department`, `academic_year`, `semester`, `section`, `include_parents`); report cards snapshotted per version; expiring hashed document access tokens. |
| **10. Finance & Accounts** | `fee_structures`, `invoices`, `payments`, `receipts`, `scholarships`, `refunds` | Immutable `payments` with unique `transaction_reference` and `receipt_number`; refunds tracked separately. |
| **11. Hostel & Library** | `hostels`, `hostel_blocks`, `hostel_rooms`, `hostel_beds`, `hostel_allocations`, `hostel_fees`, `mess_records`, `visitor_records`, `hostel_complaints`, `books`, `book_copies`, `book_issues`, `book_returns`, `reservations`, `library_fines` | Supports separate `BOYS` / `GIRLS` hostels, `TWO_SHARING` / `THREE_SHARING`, attached/common bath, and configurable facility JSON. |
| **12. Campus Services** | `laboratory_equipment`, `equipment_maintenance`, `sports_events`, `sports_teams`, `companies`, `placements`, `projects`, `project_members`, `project_reviews`, `service_requests`, `grievances` | Supports labs, sports, placements, capstone/mini/community projects, and restricted-access sensitive grievances. |
| **13. Audit & Workflows** | `audit_logs`, `record_revisions`, `approval_workflows`, `approval_actions`, `system_events` | Append-only audit trail storing actor, entity, before/after JSON snapshots, reason, approval status, IP, and session ID. |
