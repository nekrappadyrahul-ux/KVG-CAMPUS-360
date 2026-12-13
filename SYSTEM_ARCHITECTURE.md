# SYSTEM ARCHITECTURE — KVG CAMPUS 360

## 1. Architectural Principles

1. **Single Source of Truth**: One Spring Boot backend (`backend`) and one MySQL 8 relational database serve both clients (`web-app` via Vaadin and `desktop-app` via JavaFX).
2. **Zero Business-Logic Duplication**: All RBAC checks, institutional hierarchy rules, attendance calculations, VTU SGPA/CGPA/percentage/progression rules, fee computations, and report-card snapshots execute exclusively in backend Java services.
3. **Server-Derived Security Context**: Controllers never trust client-supplied `userId`, `roleId`, `studentId`, `employeeId`, or `departmentId` parameters for authorization. All scopes are resolved from the authenticated `SecurityContext` + DB assignments.
4. **Immutability & Historical Preservation**: Staff transfers, HOD transitions, marks corrections, published results, report cards, financial payments, and audit logs preserve full historical versions rather than overwriting records.
5. **Configurable Institutional & VTU Rules**: Multi-college capable (KVGCE Sullia seeded first), dynamic departments/sections, and versioned VTU regulation schemes (`AWAITING_VERIFICATION` until verified against official circulars).

---

## 2. Multi-Module Maven Topology

```text
kvg-campus-360 (parent POM, Java 21, Spring Boot 3.4.3)
 ├── backend (kvg-campus-360-backend)
 │    ├── security/       -> JWT, refresh token rotation, Argon2id/BCrypt, RBAC evaluators, rate limiting
 │    ├── institution/    -> colleges, campuses, departments, offices, programmes, years, semesters, sections
 │    ├── staff/          -> employees, profiles, hierarchy, HOD appointment workflow, transfers, onboarding
 │    ├── student/        -> students, guardians, parent-student links, admissions, mentor assignments
 │    ├── academics/      -> VTU schemes, scheme_versions, regulations, courses, subjects, timetables
 │    ├── attendance/     -> class_sessions, attendance_records, correction & approval workflows
 │    ├── assessment/     -> IA1/IA2/assignments/lab/SEE marks, locking, marks_history, grades, results
 │    ├── vtuengine/      -> SGPA, CGPA, percentage conversion, classification, backlog & progression engine
 │    ├── examination/    -> sessions, centres, rooms, seating, invigilators, hall tickets, re-exams
 │    ├── communication/  -> targeted announcements, read receipts, notifications, WhatsApp & email adapters
 │    ├── reporting/      -> versioned report cards, OpenPDF generators, POI Excel exports, signed doc tokens
 │    ├── finance/        -> fee structures, invoices, payments, receipts, scholarships, refunds
 │    ├── campus/         -> hostels, library, labs, sports, placements, projects, service requests, grievances
 │    └── audit/          -> immutable audit_logs, record_revisions, approval_workflows
 ├── web-app (kvg-campus-360-web)
 │    └── Vaadin 24 Java views, role-specific dashboards, REST/service client layer, navy/white/blue theme
 └── desktop-app (kvg-campus-360-desktop)
      └── JavaFX 21 desktop shell, token store, shared REST DTO client, role-specific workspaces
```

---

## 3. Security & Authorization Architecture

- **Authentication**:
  - `POST /api/v1/auth/login`: Verifies username/email + password (BCrypt/Argon2id), enforces failed-attempt lockout, issues short-lived JWT access token (15 min default) + opaque rotating refresh token stored hashed in `refresh_tokens` with family-reuse detection.
  - `POST /api/v1/auth/refresh`: Rotates refresh token; revokes entire token family if reuse of an already-rotated token is detected.
  - `POST /api/v1/auth/logout`: Revokes active refresh token and closes `login_sessions` record.
- **Authorization Matrix**:
  - Permission-based (`@PreAuthorize("@perm.has('...')")`) combined with scope evaluators:
    - `SUPER_ADMIN`: platform configuration, security policies, backups, audit logs (distinct from academic Principal overrides).
    - `PRINCIPAL`: college-wide dashboards, department comparisons, HOD appointment approvals, college-wide announcements.
    - `REGISTRAR`: institutional setup, staff/student onboarding, departments, academic years.
    - `HOD`: strictly scoped to their `department_id` via active `hod_appointments` / `user_roles`.
    - `FACULTY`: strictly scoped to active `subject_allocations` (classes/subjects assigned to them).
    - `MENTOR`: strictly scoped to students in active `mentor_assignments`.
    - `STUDENT`: own `student_id` only.
    - `PARENT`: strictly verified `student_guardians` links with explicit consent flags (`can_view_academics`, `can_view_fees`, `can_receive_reports`).
- **Protected Document Delivery**:
  - Generated PDFs (report cards, hall tickets, receipts) are stored outside web roots and served only through authenticated endpoints or single-purpose expiring tokens (`document_access_tokens`, hashed token + `expires_at` + `max_downloads`).

---

## 4. VTU Calculation & Progression Engine Design

1. **Scheme Version Resolution**: Every student is bound to an admission `scheme_id` and active `scheme_versions` record.
2. **Verification Guardrail**: Scheme versions default to `AWAITING_VERIFICATION`. Calculations display the exact `scheme_versions.version_code`, `verification_status`, and `official_source_reference`, and surface explicit warnings when rules have not been marked `VERIFIED`.
3. **Step-by-Step Breakdown**: Every SGPA/CGPA/progression calculation persists a deterministic JSON explanation (`results.calculation_breakdown_json`, `cgpa_records.progression_explanation`) detailing subject credits, grade points, zero-credit exclusions, failed-course handling, and conversion formula.

---

## 5. Client Synchronization (Web + Desktop)

- Both `web-app` (Vaadin) and `desktop-app` (JavaFX) authenticate against `backend` over HTTPS/REST using the same JWT/refresh flow.
- Neither client accesses MySQL directly. Every write commits through backend `@Transactional` services, guaranteeing immediate cross-client consistency.
