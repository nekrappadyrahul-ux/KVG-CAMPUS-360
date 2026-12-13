# PROJECT PROGRESS — KVG CAMPUS 360

**Last Updated:** 2026-12-13 18:46 IST  
**Current Phase:** **Phases 0–17 Completed & Verified** (`mvn clean verify` passed across `backend`, `web-app`, `desktop-app`)  
**Project Root:** `C:\Users\nekra\.gemini\antigravity\scratch\KVG-CAMPUS-360`

---

## 1. Environment & Toolchain Status (Verified Active)

- **Java:** Eclipse Temurin JDK `21.0.13.1+2-LTS` (`JAVA_HOME = C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`) — Verified.
- **Maven:** Apache Maven `3.10.3` (`C:\Users\nekra\tools\apache-maven-3.10.3`) — Verified.
- **Git:** `2.56.1` on branch `master`.
- **Docker / MySQL 8:** Container `kvg-campus-360-mysql` (`mysql:8.0.41`) running and `healthy` on port `3306`.
- **Local Environment Config:** `.env` generated safely from `deployment/environment-examples/.env.example` with strong random local credentials and secrets; verified gitignored via `git check-ignore -v .env`.

---

## Phase 18 (Frontend Completion — In Progress)

- Added `documents/api-documentation/FRONTEND_GAP_ANALYSIS.md`, mapping the requested dashboards and ERP modules to existing REST routes and their controller authorization, and recording API gaps.
- Vaadin batch 1: login now consumes the backend's nested `user.roles` and `user.permissions`; dashboard metrics remain server-scoped; system-health navigation is shown only for `PLATFORM_MANAGE`, `BACKUP_MANAGE`, or `AUDIT_READ`.
- Added a live system-health view for database status and recent migrations. The backend's unconditional `backupDirectoryConfigured` response is intentionally not displayed.
- Vaadin batch 2: added a student self-record view and verified-parent linked-student list/search, using only `/api/v1/students/me` and `/api/v1/students/parent/linked`; no client-supplied student identifiers are used.
- Vaadin batch 3: added a paginated, searchable notification inbox with unread filtering and server-authorized mark-read actions; corrected the client from the nonexistent `/notifications/my` route to `/api/v1/notifications`.
- Vaadin batch 4: added a permission-gated mentor dashboard over the current user's active mentees, with client-side display filtering to omit unrelated student/staff identifiers.
- Vaadin batch 5: added the `AUDIT_READ`-gated audit viewer with pagination and search; the UI whitelists event metadata and does not display raw before/after JSON, IP addresses, or session IDs.
- Vaadin batch 6: replaced VTU calculator demo defaults with backend-loaded schemes/versions, validated multi-subject inputs, and a backend-generated SGPA breakdown.
- JavaFX batch 1: login now consumes nested server-issued roles/permissions, logout sends the backend-required refresh/session data, dashboard labels reflect the assigned role, the admin health page is permission-gated, and a paginated/unread-filterable notification inbox supports server-verified mark-read.
- JavaFX batch 2: replaced hard-coded VTU scheme/subject examples with backend-loaded scheme selectors, validated multi-subject SGPA inputs, and backend-returned calculation breakdown; desktop tests pass (5/5).
- Vaadin batch 7: added the authenticated, recipient-scoped announcement feed with pagination, search, mark-read and required acknowledgement; focused web tests pass (2/2).
- JavaFX batch 3: added permission-gated student and verified-parent workspaces using `/students/me` and `/students/parent/linked`; student data is field-whitelisted for each audience; desktop tests pass (6/6).
- JavaFX batch 4: added `STUDENT_READ_MENTEES`-gated active mentee search/table using `/api/v1/mentors/my-mentees`, with unrelated identifiers omitted; desktop tests pass (7/7).
- JavaFX batch 5: added the recipient-scoped announcement feed with pagination, search, server-side mark-read/acknowledge actions, and response field filtering; desktop tests pass (8/8).
- JavaFX batch 6: added `AUDIT_READ`-gated audit pagination and search with a metadata-only display whitelist; desktop tests pass (9/9).
- Backend gap identified: department list/create endpoints accept `collegeId` without binding it to the caller's assignment; no department-management UI is exposed until the backend enforces that scope.
- Remaining: implement additional permission-gated Vaadin workflows in batches, expand JavaFX REST workflows, and address backend gaps only through separately authorized backend work.

## 2. Completed Work (Phases 0 & 1)

### Phase 0 (Baseline Infrastructure & Schema)
- Multi-module Maven parent + `backend`, `web-app`, `desktop-app` POMs.
- `docker-compose.yml`, `.gitignore`, `deployment/environment-examples/.env.example`, `database/backup-scripts/backup_mysql.ps1`.
- Flyway `V1__baseline_schema.sql` (79 normalized tables across 13 domains) and `V2__seed_core_rbac_and_kvg_institution.sql` (KVGCE Sullia, 28 roles, 31 permissions, 7 VTU scheme headers).

### Phase 1 (Backend Core, Security, Auth, RBAC & Audit)
1. **Flyway Migration `V3__seed_role_permissions.sql`**:
   - Mapped core RBAC roles (`SUPER_ADMIN`, `PRINCIPAL`, `REGISTRAR`, `DEAN_ACADEMICS`, `HOD`, `FACULTY`, `MENTOR`, `EXAM_CONTROLLER`, `ACCOUNTS_OFFICER`, `ADMISSION_OFFICER`, `HOSTEL_WARDEN`, `LIBRARIAN`, `LAB_INCHARGE`, `PLACEMENT_OFFICER`, `SPORTS_COORDINATOR`, `STUDENT`, `PARENT`, `AUDITOR`) to granular permissions in `role_permissions`.
2. **Backend Application & Configuration**:
   - `KvgCampusBackendApplication.java` (with `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)`), `JpaAuditingConfig.java`, `SecurityProperties.java`, `BootstrapAdminProperties.java`, updated `backend/src/main/resources/application.yml`.
3. **Exception Handling & Immutable Audit Trail**:
   - `ApiException.java`, `GlobalExceptionHandler.java` (RFC 9457 `ProblemDetail`, zero stack traces leaked).
   - `AuditLog.java`, `AuditLogRepository.java`, `AuditService.java`, `AuditController.java` (`GET /api/v1/audit-logs` gated by `AUDIT_READ`).
4. **Security, JWT, Refresh-Token Rotation & RBAC**:
   - Entities & enums: `AccountStatus`, `ScopeType`, `ClientType`, `User`, `Role`, `Permission`, `UserRole`, `RefreshToken`, `LoginSession`.
   - Repositories: `UserRepository`, `RoleRepository`, `UserRoleRepository`, `RefreshTokenRepository`, `LoginSessionRepository`.
   - Services & filters: `AuthenticatedUser`, `CustomUserDetailsService`, `JwtTokenService`, `RefreshTokenService` (SHA-256 hashed rotating tokens + replay family revocation), `ScopeSecurityService` (`@perm`), `AuthService` (Argon2id hashing, 5-attempt lockout, session tracking), `JwtAuthenticationFilter`, `SecurityConfig`, `BootstrapAdminRunner`.
   - REST API (`AuthController`): `POST /api/v1/auth/login`, `/refresh`, `/logout`, `/change-password`, `GET /me`.
5. **Verified Test Results (`mvn -pl backend test`)**:
   - `AuthIntegrationTest` (3/3): Login/RBAC (`401`/`403`/`200`), refresh token rotation + replay family revocation (`401 REFRESH_TOKEN_REVOKED`), 5-attempt lockout (`423 ACCOUNT_LOCKED`), password change revoking prior refresh tokens, and logout closing `login_sessions`.
   - `JwtTokenServiceTest` (2/2): Claims verification and tampered-token rejection.
   - `ScopeSecurityServiceTest` (2/2): Department-scoped HOD vs college-scoped Principal access rules.
   - **Total:** `7 passed, 0 failed, 0 errors, 0 skipped` against live MySQL 8.0.41 with Flyway `V1`–`V3` and Hibernate `ddl-auto: validate`.

### Phase 2 (Institution Management — Completed & Verified)
1. **JPA Entities & Repositories (`institution/entity/`, `institution/repository/`)**:
   - Mapped all 10 institutional tables matching `V1__baseline_schema.sql` (`College`, `Campus`, `Department`, `Office`, `Programme`, `AcademicYear`, `Semester`, `Section`, `Classroom`, `Laboratory`) with `DepartmentType`, `ProgrammeLevel`, `TermType`, `SemesterStatus`, `RoomType` enums and JPA auditing.
2. **DTOs, Transactional Services & Thin Controllers (`institution/dto/`, `institution/service/`, `institution/controller/`)**:
   - Implemented `CollegeStructureService`, `DepartmentProgrammeService`, and `AcademicCalendarService` with duplicate code prevention (`409`), date-range & semester-number validation (`400`), single active `is_current` academic-year switching, soft archive/restore for `Department` and `Programme`, and `AuditService` records on every mutation.
   - Implemented `CollegeStructureController`, `DepartmentProgrammeController`, and `AcademicCalendarController` under `/api/v1/institution/...` enforcing `@perm.has(...)`, `@perm.canReadCollegeStructure()`, `@perm.canAccessDepartment(...)`, and `@perm.canManageDepartment(...)` (enhanced `ScopeSecurityService`).
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `InstitutionServiceUnitTest` (4/4): Duplicate department/programme conflict, soft archive/restore toggle + audit calls, academic year date range & semester bounds validation.
   - `InstitutionIntegrationTest` (1/1 end-to-end suite): Verified role separation between `SUPER_ADMIN` (create college), `REGISTRAR` (manage departments/programmes/campuses/offices/classrooms/years/semesters/archive/restore), `PRINCIPAL` (college-wide read, blocked from mutations), `HOD` (strictly scoped to own department for sections/labs/updates, `403` on other department), `STUDENT` (`403` on admin structures), and persisted `audit_logs`.
   - **Total Backend Suite:** `12 passed, 0 failed, 0 errors, 0 skipped`.

### Phase 3 (Staff Management, Hierarchy, HOD Appointments & Transfers — Completed & Verified)
1. **JPA Entities & Repositories (`staff/entity/`, `staff/repository/`)**:
   - Mapped `Designation`, `Employee`, `StaffProfile`, `EmploymentRecord`, `ReportingRelationship`, `DepartmentAssignment`, `StaffTransfer`, `HodAppointment` matching `V1__baseline_schema.sql` (including DB-enforced virtual `active_lock` unique key on `hod_appointments`).
2. **DTOs, Services & Controllers (`staff/dto/`, `staff/service/`, `staff/controller/`)**:
   - Implemented `StaffService` (designations, onboarding with auto-generated `KVGCE-YYYY-XXXX` employee codes, login provisioning blocking direct `HOD`/`PRINCIPAL`/`SUPER_ADMIN` escalation, search/filter directory, org hierarchy tree, reporting manager cycle guard, soft status suspension/deactivation/restoration syncing `users` & revoking refresh tokens).
   - Implemented `HodAppointmentService` (propose `PENDING` -> Principal/SuperAdmin `approve` closing previous active HOD, flushing `active_lock`, revoking old `HOD` `user_roles`, and granting new scoped `HOD` role).
   - Implemented `StaffTransferService` (interdepartmental transfers/promotions/resignations/retirements preserving full `EmploymentRecord` & `DepartmentAssignment` history) and `StaffExportService` (Apache POI `.xlsx` directory + OpenPDF service history `.pdf`).
   - Implemented `StaffController` (`/api/v1/staff/...`) and `HodAppointmentController` (`/api/v1/staff/hod-appointments/...`).
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `StaffServiceUnitTest` (3/3): Blocked privileged role escalation on onboarding, self-reporting & cycle rejection, valid `.xlsx` and `.pdf` export generation.
   - `StaffIntegrationTest` (1/1 end-to-end suite): Onboarding, org hierarchy, HOD proposal/approval/replacement & permission handoff, cross-department HOD isolation (`403`), transfer preserving service history (`2` records), deactivation blocking login (`403 ACCOUNT_INACTIVE`) & restoration, plus Excel/PDF downloads.
   - **Total Backend Suite:** `16 passed, 0 failed, 0 errors, 0 skipped`.

### Phase 4 (Student, Guardian & Mentor Management — Completed & Verified)
1. **JPA Entities & Repositories (`academics/entity/Scheme`, `student/entity/`, `student/repository/`)**:
   - Mapped `Scheme`, `Student`, `Guardian`, `StudentGuardian`, `Admission`, `StudentStatusHistory`, and `MentorAssignment` matching `V1__baseline_schema.sql`.
2. **DTOs, Services & Controllers (`student/dto/`, `student/service/`, `student/controller/`)**:
   - Implemented `StudentService` (registration with duplicate admissionNumber/USN checks & optional `STUDENT` login provisioning, USN assignment, academic promotion/status history, Apache POI `.xlsx` bulk student import, strict `enforceReadAccess` IDOR isolation).
   - Implemented `GuardianService` (multi-guardian registration, verified & consent flags, optional `PARENT` login provisioning) and `MentorService` (primary/co-mentor assignment closing prior primary assignment, auto-granting `MENTOR` role, workload count, `/my-mentees` derived strictly from `SecurityContext`).
   - Implemented `StudentController` (`/api/v1/students/...`) and `MentorController` (`/api/v1/mentors/...`).
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `StudentServiceUnitTest` (3/3): Semester bounds validation, duplicate USN conflict, unverified parent denied access.
   - `StudentIntegrationTest` (1/1 end-to-end suite): Verified Student IDOR isolation (`403` on peer ID), Parent isolation (`403` on unlinked student), Mentor isolation (`403` on non-mentee, only assigned mentee in `/my-mentees`), and Excel bulk import skipping duplicate admission numbers.
   - **Total Backend Suite:** `20 passed, 0 failed, 0 errors, 0 skipped`.

### Phase 5 (Announcements, Audience Targeting & Notifications — Completed & Verified)
1. **JPA Entities & Repositories (`communication/entity/`, `communication/repository/`)**:
   - Mapped `Announcement`, `AnnouncementTarget`, `AnnouncementRecipient`, `AnnouncementRevision`, `Notification`, and `NotificationDeliveryLog` matching `V1__baseline_schema.sql`.
2. **DTOs, Services & Controllers (`communication/dto/`, `communication/service/`, `communication/controller/`)**:
   - Implemented `AudienceResolverService` supporting 20 audience targeting types (`ENTIRE_COLLEGE`, `DEPARTMENT`, `SECTION`, `HOSTEL_RESIDENTS`, `BOYS_HOSTEL`, `GIRLS_HOSTEL`, `INDIVIDUAL_STUDENT`, etc.) with `includeParents` consent filtering and strict mentor section isolation.
   - Implemented `AnnouncementService` (draft/schedule/publish/archive, audience preview, immutable `AnnouncementRevision` edits, read/acknowledge tracking) and `NotificationService` (in-app notifications + JavaMail adapter with honest `DELIVERED`/`SENT`/`NOT_CONFIGURED`/`FAILED` logging).
   - Implemented `AnnouncementController` (`/api/v1/announcements/...`) and `NotificationController` (`/api/v1/notifications/...`).
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `AnnouncementServiceUnitTest` (2/2): Blocked mentor college-wide and unrelated-section publishing (`403`).
   - `AnnouncementIntegrationTest` (1/1 end-to-end suite): Verified section-scoped mentor announcement + `includeParents=true` delivery, cross-section isolation (Section B excluded), revision history, read/acknowledgement, and college-wide notice delivery + notification feed.
   - **Total Backend Suite:** `23 passed, 0 failed, 0 errors, 0 skipped`.

### Phase 6 (Timetable, Course Catalog, Attendance & Correction Workflow — Completed & Verified)
1. **Flyway Migration `V4__timetable_slots.sql`**: Added `timetable_slots` and `academic_calendar_events`.
2. **Academics & Attendance Modules (`academics/`, `attendance/`)**:
   - `Course`, `Subject`, `SubjectAllocation` entities/repos/DTOs/`CourseCatalogService`/`CourseCatalogController`.
   - `TimetableSlot`, `AcademicCalendarEvent`, `ClassSession`, `AttendanceRecord`, `AttendanceCorrection`, `AttendanceApproval` entities/repos/DTOs.
   - `TimetableService` with faculty, classroom, laboratory, and section overlap clash detection (`409`).
   - `AttendanceService` enforcing faculty subject allocation (`403`), computing conducted/attended hours & percentages with low-attendance alerts, and full `PENDING -> APPROVED/REJECTED` correction workflow with immutable `audit_logs` JSON snapshots.
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `TimetableAttendanceIntegrationTest` (1/1): Faculty/room clashes (`409`), unallocated faculty blocked (`403`), attendance marking (`201`), low-attendance alert (`0.0%`), student IDOR isolation (`403`), and Principal-approved correction updating student summary to `100.0%`.
   - **Total Backend Suite:** `24 passed, 0 failed, 0 errors, 0 skipped`.

### Phase 7 (VTU Scheme Configuration, Assessments & Versioned Marks — Completed & Verified)
1. **Entities & Repositories (`academics/`, `assessment/`)**:
   - Mapped `SchemeVersion`, `Regulation`, `SubjectCredit`, `Assessment`, `AssessmentComponent`, `Mark`, `MarksHistory`, `GradeScale`, `Grade`, `Result`, `SgpaRecord`, `CgpaRecord` matching `V1__baseline_schema.sql`.
2. **Services & Controllers**:
   - `SchemeConfigurationService` & `SchemeConfigurationController` (`/api/v1/schemes/...`): scheme versions defaulting to `AWAITING_VERIFICATION`, verification with official circular reference (`VERIFIED`), regulations, subject credits, and grade scales.
   - `AssessmentService` & `AssessmentController` (`/api/v1/assessments/...`): IA/Lab/Project/SEE creation, faculty marks entry gated by `SubjectAllocation` (`403` if unassigned), `DRAFT -> SUBMITTED -> HOD_APPROVED -> LOCKED` workflow (`409` on locked overwrite), and authorized reopening with immutable `MarksHistory` + `AuditService` logs.
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `AssessmentSchemeIntegrationTest` (1/1): `25 passed, 0 failed`.

### Phase 8 (VTU SGPA, CGPA, Percentage, Backlog & Progression Engine — Completed & Verified)
1. **Entities, DTOs & Services (`vtuengine/`)**:
   - Mapped `BacklogRecord` (`backlog_records`) with `FailureReason` (`FAILED_SEE`, `INSUFFICIENT_CIE`, `ATTENDANCE_SHORTAGE`, `ABSENT`, `OTHER`).
   - Implemented `VtuCalculationService` & `VtuEngineController` (`/api/v1/vtu/...`): grade recording with multi-attempt history and auto-backlog sync/clearance, scheme-aware SGPA (excluding zero-credit courses, respecting `includeFailedInSgpaDenominator`), CGPA (latest attempt per subject), percentage conversion (`CGPA * 10` vs `(CGPA - 0.75) * 10`), degree classification, vertical progression evaluation, and what-if simulator.
2. **Verified Test Results (`mvn -pl backend test`)**:
   - `VtuCalculationServiceUnitTest` (2/2) + `VtuEngineIntegrationTest` (1/1): `28 passed, 0 failed`.

### Phase 9 (Mentor Report Cards, OpenPDF & WhatsApp Sharing — Completed & Verified)
1. **Entities, Services & Controllers (`reporting/`)**:
   - Mapped `ReportCard`, `ReportCardVersion`, `ReportDocument`, `DocumentAccessToken`, `ParentCommunication`.
   - Implemented `ReportCardService` & `ReportCardController` (`/api/v1/reports/...`): OpenPDF report card generation with SHA-256 checksum & immutable JSON snapshots, version increments (`v1`, `v2`), expiring hashed download tokens (`/api/v1/reports/documents/{id}/download?token=...`), and consent-checked WhatsApp Business API / click-to-chat deep-link fallback.
2. **Verified Test Results (`mvn -pl backend test`)**:
   - `ReportCardIntegrationTest` (1/1): `29 passed, 0 failed`.

### Phases 10 & 11 (Examination Centre & Finance/Accounts — Completed & Verified)
1. **Examination Centre (`examination/`)**: `ExaminationSession`, `ExamCentre`, `ExamRoom`, `ExamRegistration`, `SeatingAllocation` (room capacity check `409`), `Invigilator`, `HallTicket`, `ExaminationAttendance` via `ExaminationController` (`/api/v1/examinations/...`).
2. **Finance & Accounts (`finance/`)**: `FeeStructure`, `Invoice`, immutable `Payment`, `Receipt`, `Scholarship`, `Refund` via `FinanceController` (`/api/v1/finance/...`) with overpayment protection (`400`) and student IDOR isolation (`403`).
3. **Verified Test Results (`mvn -pl backend test`)**:
   - `ExamAndFinanceIntegrationTest` (1/1): `30 passed, 0 failed`.

### Phases 12–14 (Hostel, Library, Laboratory, Sports, Placements & Projects — Completed & Verified)
1. **Hostel (`hostel/`)**: `Hostel`, `HostelBlock`, `HostelRoom`, `HostelBed`, `HostelAllocation` (occupied/vacate sync), `HostelComplaint` via `HostelController` (`/api/v1/hostels/...`).
2. **Library & Laboratory (`library/`, `laboratory/`)**: `Book`, `BookCopy`, `BookIssue`, `BookReturn`, `LibraryFine` (₹5/day overdue calculation) via `LibraryController` (`/api/v1/library/...`); `LaboratoryEquipment`, `EquipmentMaintenance` via `LaboratoryController` (`/api/v1/laboratories/...`).
3. **Sports, Placements & Projects (`campus/`)**: `SportsEvent`, `SportsTeam`, `Company`, `Placement`, `Project`, `ProjectMember`, `ProjectReview` via `CampusActivitiesController` (`/api/v1/campus/...`).
4. **Verified Test Results (`mvn -pl backend test`)**:
   - `CampusServicesIntegrationTest` (1/1): **`31 passed, 0 failed, 0 errors, 0 skipped`** (`403` backend Java files, `98` JPA repositories, Flyway V1–V4 validated, Hibernate `ddl-auto: validate` passed).

### Phase 15 (Service Requests, Grievances, Dashboards, Global Search & System Admin — Completed & Verified)
- `ServiceRequest` & `Grievance` (`service/`) with restricted access on sensitive grievances (`403` to unrelated users) and status workflow (`SUBMITTED` -> `RESOLVED`).
- `DashboardService` & `DashboardController` (`/api/v1/dashboard/summary`) returning live MySQL counts by role scope (`COLLEGE`, `STUDENT`, `PERSONAL`).
- `GlobalSearchService` & `GlobalSearchController` (`/api/v1/search?q=...`) with permission-aware filtering.
- `SystemAdminController` (`/api/v1/admin/system/health`) reporting DB status, backup directory, and Flyway migration history.
- `Phase15IntegrationTest`: **`32 passed, 0 failed, 0 errors, 0 skipped`** (`414` backend Java classes, `100` JPA repositories).

### Phase 16 (Vaadin 24 Web ERP & JavaFX 21 Desktop Client — Completed & Verified)
- **`web-app/` (`edu.kvgce.campus360.web`):** `KvgCampusWebApplication`, `BackendApiClient` (Spring `RestClient` + `VaadinSession`), `LoginView`, `MainLayout`, `DashboardView`, `AcademicsVtuView`, `DirectoryView`, `CampusHubView`, `KvgCampusWebApplicationTest` (`1/1` passing).
- **`desktop-app/` (`edu.kvgce.campus360.desktop`):** `DesktopApiClient` (`java.net.http.HttpClient`), `KvgCampusDesktopApp` (JavaFX 21 UI with Login, Dashboard, VTU Calculator, Global Search, Service Requests), `DesktopApiClientTest` (`1/1` passing).

### Phase 17 (Multi-Module Verification & Delivery — Completed & Verified)
- Executed `mvn clean verify` across all 4 reactor modules:
  - `KVG CAMPUS 360` (root POM): `SUCCESS`
  - `KVG CAMPUS 360 - Backend`: `SUCCESS` (`32/32` passing)
  - `KVG CAMPUS 360 - Web Application`: `SUCCESS` (`1/1` passing)
  - `KVG CAMPUS 360 - Desktop Application`: `SUCCESS` (`1/1` passing)

---

## 3. Remaining Tasks

- None in core implementation. Optional production credentials (SMTP, WhatsApp Business Cloud API) can be populated in `.env` when deploying to institutional servers.

---

## 4. Exact Stopping Point & Next Task

- **Status:** All 17 phases implemented, verified with `mvn clean verify`, and committed on `master`.
