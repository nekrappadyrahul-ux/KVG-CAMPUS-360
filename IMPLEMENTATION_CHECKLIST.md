# IMPLEMENTATION CHECKLIST — KVG CAMPUS 360

Legend: `[x]` Completed | `[-]` In Progress / Partially Completed | `[ ]` Not Started

---

## Phase 0: Project Audit, Architecture & Baseline Setup
- [x] Audit existing workspace, toolchain, and environment.
- [x] Create multi-module Maven structure (`pom.xml`, `backend/pom.xml`, `web-app/pom.xml`, `desktop-app/pom.xml`).
- [x] Create MySQL 8 Docker Compose setup (`docker-compose.yml`), `.env.example`, and local gitignored `.env`.
- [x] Start and verify healthy MySQL 8.0.41 container (`kvg-campus-360-mysql`).
- [x] Configure Spring Boot `application.yml` for `backend` and `web-app`.
- [x] Write Flyway `V1__baseline_schema.sql` (79 tables) & `V2__seed_core_rbac_and_kvg_institution.sql`.
- [x] Write living documentation suite.

## Phase 1: Backend Core, Security, Auth, Users, Roles & Permissions
- [x] `KvgCampusBackendApplication` main entry point + JPA auditing (`JpaAuditingConfig`) + DTO page serialization (`VIA_DTO`).
- [x] Flyway `V3__seed_role_permissions.sql` mapping core roles to permissions.
- [x] JPA entities & repositories for `users`, `roles`, `permissions`, `user_roles`, `refresh_tokens`, `login_sessions`, `audit_logs`.
- [x] Password encoder (`Argon2PasswordEncoder`), 5-attempt failed login lockout (`423 Locked`), and password change flow.
- [x] JWT access token provider (`JwtTokenService`) + opaque SHA-256 refresh token rotation with family reuse detection (`RefreshTokenService`).
- [x] Custom `@PreAuthorize` permission & scope evaluator (`ScopeSecurityService` bean `@perm`) deriving identity strictly from `SecurityContext`.
- [x] Auth REST controller (`/api/v1/auth/login`, `/refresh`, `/logout`, `/change-password`, `/me`), `AuditController`, and `GlobalExceptionHandler` (`ProblemDetail`).
- [x] Controlled bootstrap admin initializer (`BootstrapAdminRunner`, env-guarded `BOOTSTRAP_ADMIN_ENABLED`).
- [x] Unit & MySQL integration tests (`7/7` passing: auth, lockout, refresh rotation/replay revocation, password change, logout, RBAC `401`/`403`/`200`, department scope).
- [ ] *Deferred to Phase 1/2 refinement if needed:* `PasswordResetToken` email-token endpoint & `dev`-only demo seed loader.

## Phase 2: College, Departments, Programmes, Academic Years, Semesters & Sections
- [x] Entities, services, DTOs, and REST APIs for `colleges`, `campuses`, `departments`, `offices`, `programmes`, `academic_years`, `semesters`, `sections`, `classrooms`, `laboratories`.
- [x] Archive/Restore workflows for departments and programmes (soft archival).
- [x] Tests verifying Principal vs Registrar vs Super Admin separation and HOD department isolation (`12/12` backend tests passing).

## Phase 3: Staff Management, Org Hierarchy, HOD Appointments & Transfers
- [x] Staff onboarding service + configurable Employee ID generator + privileged role escalation guard.
- [x] Organizational hierarchy service (`reporting_relationships` primary/secondary, cycle protection, org tree DTO).
- [x] Approved HOD appointment & replacement workflow (`hod_appointments` + permission sync + closing previous appointment).
- [x] Staff transfers, promotions, suspensions, deactivations, restorations, and service history PDF/Excel export.
- [x] Tests verifying department isolation and single active HOD invariant (`16/16` backend tests passing).

## Phase 4: Student Management, Guardians, Admissions & Mentoring
- [x] Student admission/registration, bulk Excel import with duplicate check, USN assignment, promotion, and status history.
- [x] Multi-guardian registration, verification, consent flags, and parent-student linking.
- [x] Mentor & co-mentor assignment, student transfer between mentors, workload views.
- [x] Tests verifying student/parent/mentor IDOR prevention (`20/20` backend tests passing).

## Phase 5: Announcements, Audience Targeting & Notifications
- [x] Announcement composer (draft, preview, approval, schedule, publish, revision history, pin, archive).
- [x] 20 audience targeting scopes (college, department, year, semester, section, parents, hostels, custom).
- [x] Read receipts, acknowledgements, in-app notification bell, JavaMail adapter, and honest delivery logs.
- [x] Tests verifying section-scoped mentor announcements never leak to other sections (`23/23` backend tests passing).

## Phase 6: Timetable & Attendance Management
- [x] Timetable builder with faculty/room/lab/class clash detection (`V4__timetable_slots.sql`).
- [x] Session-based & subject-wise attendance marking (`PRESENT`, `ABSENT`, `LATE`, `ON_DUTY`, `MEDICAL_LEAVE`, `APPROVED_LEAVE`) with faculty allocation check.
- [x] Attendance correction request + approval workflow + JSON audit history + shortage alerts (`24/24` backend tests passing).

## Phase 7: VTU Academic Scheme, Syllabus, Assessments & Marks
- [x] Scheme version, regulation configuration, verification status (`AWAITING_VERIFICATION` -> `VERIFIED`), grade scale & subject credit configuration.
- [x] Course/subject catalog and subject allocations.
- [x] IA 1, IA 2, IA 3, assignments, lab, project, and SEE marks entry, locking, HOD approval, and versioned reopening (`marks_history`).
- [x] Tests verifying faculty cannot edit unassigned subject marks (`403`) and locked marks cannot be silently overwritten (`409`) (`25/25` passing).

## Phase 8: VTU SGPA, CGPA, Percentage, Backlog & Progression Engine
- [x] Scheme-aware SGPA calculator (`zero_credit` exclusion, scheme-specific failed course rules).
- [x] Scheme-aware CGPA, percentage conversion (`CGPA * 10` vs `(CGPA - 0.75) * 10`), and degree classification.
- [x] Backlog tracking (`F`, `AB`, `NE`, `DX`, `NS`, `NP`), attempt clearing, and vertical progression eligibility engine (`28/28` passing).

## Phase 9: Mentor Dashboard, Versioned PDF Report Cards & WhatsApp Sharing
- [x] Individual report card generation (OpenPDF) bound to immutable `report_card_versions` JSON snapshots and SHA-256 checksums.
- [x] Expiring hashed document access tokens (`document_access_tokens`).
- [x] WhatsApp Business Cloud API adapter + click-to-chat deep-link fallback respecting guardian consent (`29/29` passing).

## Phase 10: Examination Centre & Re-Examination Management
- [x] Exam sessions, centres, rooms, registrations, approval, seating allocation capacity checks, invigilator roster, hall ticket issuance, exam attendance.

## Phase 11: Admissions, Accounts & Financial Management
- [x] Fee structures, invoices, immutable payments, receipts, overpayment guard, scholarships, refunds, and student IDOR isolation (`30/30` passing).

## Phase 12: Hostel & Mess Management
- [x] Boys' & Girls' hostels, blocks, rooms, beds, allocations/vacate sync, and hostel complaints.

## Phase 13: Library & Laboratory Management
- [x] Book catalogue, physical copies, issue/return with ₹5/day overdue fine calculation, and `my-issues` feed.
- [x] Lab equipment inventory and calibration/maintenance logs.

## Phase 14: Sports, Research, Projects, Internships & Placements
- [x] Sports events and teams.
- [x] Projects, project members, and review records.
- [x] Company profiles, placement drives, and eligibility criteria (`31/31` passing).

## Phase 15: Campus Offices, Grievances, Backup & System Admin
- [x] Campus service requests & restricted-access grievances (`403` to unrelated users).
- [x] Role-based dashboards (`/api/v1/dashboard/summary`), global permission-aware search (`/api/v1/search`), and system health/Flyway monitor (`/api/v1/admin/system/health`) (`32/32` backend tests passing).

## Phase 16: Vaadin Web App & JavaFX Desktop App Full Integration
- [x] Vaadin 24 web app (`web-app/`) with navy/white/blue UI, login, dashboard, VTU calculator, global search, and service requests consuming `backend/` REST APIs (`1/1` passing).
- [x] JavaFX 21 desktop app (`desktop-app/`) consuming the same `backend/` REST APIs (`1/1` passing).

## Phase 17: Security Audit, Full QA Suite, Packaging & Final Delivery
- [x] Full multi-module `mvn clean verify` (`BUILD SUCCESS` across root, `backend`, `web-app`, `desktop-app`).
- [x] Updated `README.md`, `PROJECT_PROGRESS.md`, `IMPLEMENTATION_CHECKLIST.md`, and `AI_PROGRESS_HANDOFF.md`.

## Phase 18: Frontend Completion (In Progress)
- [x] Document requested-screen coverage, existing API routes/permissions, and backend blockers in `documents/api-documentation/FRONTEND_GAP_ANALYSIS.md`.
- [x] Vaadin batch 1: retain server-issued roles/permissions, show live permission-scoped role dashboard metrics, add permission-gated system health/migration view, and fix logout request to match the backend contract (`web-app` focused tests: 3/3 passed).
- [x] Vaadin batch 2: add current-student and verified-parent linked-student workflows using backend-scoped endpoints; focused web compile/tests passed (4/4), including a parent-data privacy assertion.
- [x] Vaadin batch 3: add paginated notification inbox, unread filter, and mark-read action through the authenticated notification API; focused web compile/tests passed (7/7).
- [x] Vaadin batch 4: add permission-gated mentor active-mentee dashboard; focused web compile/tests passed (8/8), including assignment-identifier privacy coverage.
- [x] Vaadin batch 5: add `AUDIT_READ`-gated audit browsing with pagination/search and safe field whitelisting; focused web compile/tests passed (10/10).
- [x] Vaadin batch 6: replace VTU calculator defaults with backend scheme/version selectors, validate multi-subject simulation input, and show backend SGPA breakdown; focused web compile/tests passed (12/12).
- [x] JavaFX batch 1: fix nested identity/permission parsing and logout contract; add role-labeled dashboard, permission-gated system health, and server-paginated notification inbox (`DesktopApiClientTest`: 4/4).
- [x] JavaFX batch 2: replace VTU sample IDs/subjects with backend scheme/version selectors and validated multi-subject SGPA simulator (`DesktopApiClientTest`: 5/5).
- [x] Vaadin batch 7: add recipient-scoped announcements with pagination, search, read/acknowledge actions; focused web tests passed (2/2).
- [x] JavaFX batch 3: add permission-gated own-student and verified-parent workspaces with sanitized fields (`DesktopApiClientTest`: 6/6).
- [x] JavaFX batch 4: add permission-gated active mentor workspace with searchable, sanitized mentee assignments (`DesktopApiClientTest`: 7/7).
- [x] JavaFX batch 5: add recipient-scoped announcement feed with pagination and backend read/acknowledge actions (`DesktopApiClientTest`: 8/8).
- [x] JavaFX batch 6: add `AUDIT_READ`-gated audit search/pagination and exclude raw audit payloads/IPs from the client view (`DesktopApiClientTest`: 9/9).
- [ ] Implement permission-aware Vaadin dashboards and ERP workflows in tested batches.
- [ ] Expand JavaFX workflows using only existing authorized backend REST APIs.
