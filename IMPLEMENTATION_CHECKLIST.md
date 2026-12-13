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
- [ ] Scheme version, regulation document upload, verification status (`AWAITING_VERIFICATION` -> `VERIFIED`), grade scale configuration.
- [ ] Course/subject catalog, prerequisites, course equivalences, subject allocations.
- [ ] IA 1, IA 2, IA 3, assignments, lab, project, and SEE marks entry, locking, HOD approval, and versioned reopening.
- [ ] Tests verifying faculty cannot edit unassigned subject marks and published marks cannot be silently overwritten.

## Phase 8: VTU SGPA, CGPA, Percentage, Backlog & Progression Engine
- [ ] Scheme-aware SGPA calculator (`zero_credit` exclusion, scheme-specific failed course rules).
- [ ] Scheme-aware CGPA, percentage conversion (`CGPA * 10` vs `(CGPA - 0.75) * 10` vs circular versions), and degree classification.
- [ ] Backlog dashboard (`F`, `AB`, `NE`, `DX`, `NS`, `NP`), re-exam registration, and vertical progression eligibility engine with step-by-step explanations.

## Phase 9: Mentor Dashboard, Versioned PDF Report Cards & WhatsApp Sharing
- [ ] Individual & bulk report card generation (OpenPDF) bound to immutable `report_card_versions` JSON snapshots.
- [ ] Expiring signed/hashed document access tokens (`document_access_tokens`).
- [ ] WhatsApp Business Cloud API adapter + click-to-chat deep-link fallback when unconfigured (honest delivery tracking).

## Phase 10: Examination Centre & Re-Examination Management
- [ ] Exam sessions, notifications, eligibility verification, exam registration, hall ticket PDF generation.
- [ ] Room/seating allocation, invigilator duty roster, exam attendance, revaluation/photocopy/challenge valuation, result publication.

## Phase 11: Admissions, Accounts & Financial Management
- [ ] Configurable admission workflow (KCET, COMEDK, Management, SNQ).
- [ ] Fee structures, invoices, immutable payments, PDF receipts, scholarships, concessions, refunds, and financial reports.

## Phase 12: Hostel & Mess Management
- [ ] Separate Boys' & Girls' hostels, blocks, rooms (`TWO_SHARING`/`THREE_SHARING`, attached/common bath), beds, allocations.
- [ ] Mess attendance, visitor register, leave applications, hostel complaints, and configurable room facility inventory.

## Phase 13: Library & Laboratory Management
- [ ] Book catalogue, physical copies, digital/VTU Consortium links, issue/return/renewal, reservations, fines.
- [ ] Lab equipment inventory, calibration/maintenance logs, issue records, and damage reports.

## Phase 14: Sports, Research, Projects, Internships & Placements
- [ ] Sports categories, teams, events, achievements, NSS/cultural/clubs.
- [ ] Mini/major/final-year/community/research project lifecycle, logbooks, review rubrics, dissertation uploads.
- [ ] Company profiles, placement drives, eligibility filters, interview rounds, offers, internship tracking.

## Phase 15: Campus Offices, Grievances, Backup & System Admin
- [ ] Campus offices (IT, Transport, Anti-Ragging, IQAC, Medical, Maintenance, Alumni) + service request workflow.
- [ ] Restricted-access grievances, global permission-aware search, MySQL backup/restore scripts & admin monitor.

## Phase 16: Vaadin Web App & JavaFX Desktop App Full Integration
- [ ] Vaadin 24 theme (navy/white/subtle blue, light/dark, reduced-motion support) + role-specific dashboards for all roles.
- [ ] JavaFX 21 desktop shell + shared REST DTO client + synchronized dashboards and CRUD workflows across web & desktop.

## Phase 17: Security Audit, Full QA Suite, Packaging & Final Delivery
- [ ] Complete unit, repository, API, security (IDOR/RBAC/CSRF/CORS/upload), and cross-client integration tests (`mvn clean verify`).
- [ ] Complete user manual, OpenAPI export, deployment guide, desktop packaging, and final acceptance verification (Scenarios 1–24).
