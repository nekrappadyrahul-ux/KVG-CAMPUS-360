# Frontend Gap Analysis

## Current frontend baseline

The Vaadin app contains login, one generic dashboard, VTU calculator, global
search, and a service-request form. `BackendApiClient` stores the access token
in the Vaadin session and sends it as a bearer token. Login currently reads
`roles` from the wrong response level: the backend returns `user.roles`,
`user.permissions`, and scoped `user.assignments`. Consequently, role-aware
navigation is not currently possible. The JavaFX app has login, dashboard,
VTU calculator, global search, and service requests; it has no corresponding
role-specific workflows.

The backend login response and `/api/v1/auth/me` expose the server-issued
roles, permissions, and scope assignments. The web client must use these values
only to tailor navigation and must continue to rely on backend authorization
for every operation. The UI must not accept client-selected user, student,
department, or scope identifiers as proof of authorization.

## Required screen-to-API and permission map

Permission names below are the exact codes used by existing controller
authorization. `Authenticated` means the endpoint itself requires an
authenticated session, not a new permission. Where access is scoped to the
current user or department, preserve that server-side check and do not widen it
in the client.

| Screen / workflow | Existing API operations | Existing authorization / frontend gap |
|---|---|---|
| Super Admin dashboard / system health | `GET /api/v1/dashboard/summary`; `GET /api/v1/admin/system/health`; `GET /api/v1/audit-logs` | Summary requires authentication and server-selects its scope. Health allows `PLATFORM_MANAGE`, `BACKUP_MANAGE`, or `AUDIT_READ`; audit read requires `AUDIT_READ`. No dedicated admin dashboard aggregates API exists. |
| Principal dashboard | `GET /api/v1/dashboard/summary`; college structure, staff, student, finance, announcement, audit and service-request APIs as separately authorized | Summary can be college-wide only if server scope permits. No principal-only dashboard or queue endpoint; do not infer college access from the `PRINCIPAL` role label. |
| Registrar dashboard | Dashboard summary; `/api/v1/students`, `/api/v1/institution` academic years/semesters/sections, `/api/v1/examinations`, `/api/v1/reports` | Access is governed by each endpoint’s permission and scope, not the role name. No registrar-specific aggregate endpoint. |
| HOD dashboard | Dashboard summary; department/programme/section, staff, timetable, attendance, assessment, mentor, and HOD-appointment APIs | Department read/manage operations use `canAccessDepartment`, `canManageDepartment`, `DEPARTMENT_MANAGE_OWN`, or `DEPARTMENT_MANAGE_ALL`. No HOD-specific dashboard endpoint. Department ID must not be trusted from a UI selection. |
| Faculty dashboard | Dashboard summary; timetable faculty/section reads, attendance marking, assessment/marks, assigned-student/report operations | Write APIs require `ATTENDANCE_MARK`, `MARKS_ENTER_ASSIGNED`, etc.; timetable read APIs require authentication but are scoped by backend. No faculty dashboard aggregate or general assigned-course list API. |
| Mentor dashboard | `GET /api/v1/mentors/my-mentees`; student and assessment reads | Mentee list requires `STUDENT_READ_MENTEES`; workload access uses college/department checks. No mentor-specific dashboard summary. |
| Student dashboard | Dashboard summary; `GET /api/v1/students/me`; own invoices/payments, attendance summary, backlogs, hall tickets, library issues, notifications, announcement feed, service requests | Summary applies the student scope only to users with the `STUDENT` role. Other own-data routes have differing server checks; use `/me` or server-linked data instead of arbitrary IDs. |
| Parent/guardian dashboard | `GET /api/v1/students/parent/linked`; student, attendance, invoice/payment, hall-ticket, backlog routes | Linked-student list requires `PARENT_READ_LINKED`; detail routes generally require authentication and must retain backend isolation. No parent-specific dashboard endpoint. Avoid accepting arbitrary student IDs. |
| Institution and campus | `/api/v1/institution` colleges, campuses, offices, classrooms | Structure reads use `canReadCollegeStructure`; mutations use `PLATFORM_MANAGE` or `COLLEGE_MANAGE`. Campus/office/classroom list and create exist; update/delete operations are absent. |
| Departments and programmes | `/api/v1/institution` departments, programmes, laboratories | Reads and writes enforce college/department scope and `DEPARTMENT_MANAGE_ALL`, `DEPARTMENT_MANAGE_OWN`, or `COLLEGE_MANAGE`. Archive/restore exists for departments/programmes; programme detail/update is absent. |
| Staff and HOD appointments | `/api/v1/staff` designations, staff, hierarchy, transfers, service history, exports; `/api/v1/staff/hod-appointments` | Exact staff permissions include `STAFF_MANAGE`, `STAFF_READ_DEPARTMENT`; HOD approvals require `HOD_APPOINT_APPROVE`. Most staff operations are present. |
| Student registration and management | `/api/v1/students` list/create/import/detail, USN, promotion, guardians; `/me`; `/parent/linked` | Create/import/update-like actions require `STUDENT_MANAGE`; reads require college/department/admission access or self/parent permission. No general student PUT/update endpoint. |
| Academic years, semesters, sections | `/api/v1/institution` academic-years, semesters, sections | Reads require college/department scope; creation/status changes require `COLLEGE_MANAGE` or section department management. |
| Subjects and course allocation | `POST /api/v1/academics/courses`, `/subjects`, `/subject-allocations`; scheme reads/configuration under `/api/v1/schemes` | Writes require department management or `VTU_SCHEME_CONFIGURE`. Course, subject, and allocation list/detail APIs are absent. |
| Timetable | `/api/v1/timetable/slots`, section/faculty reads, calendar-events | Slot/calendar writes require department/college permissions; reads require authentication. No general timetable list/search endpoint beyond section/faculty keys. |
| Attendance | `POST /api/v1/attendance/sessions`, corrections/decisions; student summary | Mark/correction operations require `ATTENDANCE_MARK`, `ATTENDANCE_CORRECT_APPROVE`, or department management. No attendance-session list/detail or class roster API. |
| Assessments and marks | `/api/v1/assessments` list/create, marks, history, submit/approve/lock/reopen | Writes require `MARKS_ENTER_ASSIGNED`, `MARKS_APPROVE_DEPARTMENT`, or `RESULTS_PUBLISH`; history has corresponding approval/audit checks. Assessment listing requires authentication; scoped data checks remain backend-owned. |
| VTU SGPA/CGPA/backlogs | `/api/v1/vtu` calculator, grade entry, student SGPA/CGPA progression, backlogs; `/api/v1/schemes` | Calculator/backlog routes require authentication; result writes require `RESULTS_PUBLISH` or `MARKS_APPROVE_DEPARTMENT`. Schemes and versions are readable; scheme configuration writes require `VTU_SCHEME_CONFIGURE`. |
| Examinations and hall tickets | `/api/v1/examinations` sessions, centres, rooms, registrations, seating, invigilators, hall tickets, attendance | Management writes require `EXAM_MANAGE`; registration allows `EXAM_MANAGE` or `STUDENT_READ_OWN`; hall-ticket read is authenticated and student-scoped. No explicit PDF hall-ticket download endpoint. |
| Fees and payments | `/api/v1/finance` fee structures, invoices, payments, scholarships, refunds | Finance writes require `FINANCE_MANAGE`; reads are authenticated and student-ID scoped. No general finance summary/list-all-invoices endpoint. |
| Hostel | `/api/v1/hostels` hostels, blocks, rooms, beds, allocations, vacating, complaints | Management writes require `HOSTEL_MANAGE`; reads are authenticated. Complaints allow authenticated users. No allocation/complaint list or student-specific housing status API. |
| Library | `/api/v1/library` books, copies, issues, returns, my-issues | Writes require `LIBRARY_MANAGE`; books and own issues are authenticated. No staff issue-history/search API. |
| Laboratories | `/api/v1/institution/laboratories`; `/api/v1/laboratories/equipment` and maintenance | Department access and `LAB_MANAGE` govern writes; equipment read requires authentication. Equipment list filters must respect backend scope. |
| Sports and placement | `/api/v1/campus` sports events/teams, companies, placement drives, projects/reviews | Sports writes require `SPORTS_MANAGE`; placement writes `PLACEMENT_MANAGE`; placement-drive read authenticated. Sports and company list/detail APIs are absent. |
| Announcements and notifications | `/api/v1/announcements` preview/create/publish/update/archive/feed/read; `/api/v1/notifications` list/read/delivery logs | Publishing requires `ANNOUNCEMENT_PUBLISH_COLLEGE` or `ANNOUNCEMENT_PUBLISH_SCOPED`; feeds and notification reads require authentication. Delivery logs require `AUDIT_READ` or `PLATFORM_MANAGE`. |
| Service requests and grievances | `/api/v1/service-requests` create, my list, detail, status | Create/my-list/detail require authentication; status handling requires `SERVICE_REQUEST_HANDLE`, `PRINCIPAL`, or `SUPER_ADMIN`. There is no authorized queue/list-all endpoint. Sensitive grievance restrictions remain server-enforced. |
| Reports and PDF exports | `/api/v1/reports/cards`, document download/share; `/api/v1/staff/export/excel`; staff service-history PDF | Report generation requires `REPORT_CARD_GENERATE`, `MARKS_APPROVE_DEPARTMENT`, or `RESULTS_PUBLISH`; document download is backend-authorized/tokenized. Staff export uses college read. There is no generic PDF/report export API. |
| Audit logs and system health | `GET /api/v1/audit-logs`; `GET /api/v1/admin/system/health`; notification delivery logs | Audit requires `AUDIT_READ`; health requires `PLATFORM_MANAGE`, `BACKUP_MANAGE`, or `AUDIT_READ`. No system mutation/backup execution endpoint appears in the current controller surface. |

## First implementation batch

1. **Role-aware dashboards and system health:** `GET /api/v1/dashboard/summary`
   is the only shared dashboard aggregate. Keep the dashboard metrics and scope
   server-derived, retain the backend-issued identity/permissions, and expose
   the system-health route only for its actual permissions. Role-specific
   metrics beyond the summary response are blocked by missing backend
   aggregates.
2. **Student and parent self-service:** use `/api/v1/students/me` and
   `/api/v1/students/parent/linked`, then only the authorized own/linked
   endpoints. Do not construct student ID selectors from client input.
3. **Registrar and HOD academic operations:** deliver institution, student,
   staff, calendar, course, and timetable workflows using the routes above;
   preserve each server permission and department-scope check.

Batch 1 implements the available server-scoped dashboard and a permission-
gated system-health/migration view. Navigation uses the login response's
server-issued permissions; authenticated-only existing views remain available
to authenticated users. Dashboard labels may reflect known role codes, but
data and metrics come exclusively from the backend summary response.

Batch 2 adds the student self-record screen and a searchable parent view of
verified linked students. These screens call only `/students/me` and
`/students/parent/linked`, and the parent table intentionally omits personal
contact and birth-date fields returned in the DTO.

Batch 3 adds the authenticated notification inbox using the actual
`GET /api/v1/notifications` paged endpoint and `POST
/api/v1/notifications/{id}/read`; the backend scopes notification listing to
the current account and verifies ownership before marking an item read.

Batch 4 adds the mentor dashboard using `GET /api/v1/mentors/my-mentees`, which
returns the current mentor's active assignments. The view displays only the
student name, USN, assignment type, effective dates, and active status.

Batch 5 adds a paginated, searchable audit viewer behind `AUDIT_READ`.
Although the controller serializes the full audit entity, the UI retains and
displays only event timestamp, actor username, action, entity type, and
approval status.

Batch 6 replaces the calculator's hard-coded scheme/subject example with
backend-loaded schemes and versions and user-entered validated subjects.
`POST /api/v1/vtu/calculator/simulate` remains the sole SGPA calculation
engine; the client displays its response and does not duplicate VTU logic.

The first JavaFX batch now consumes the same nested login identity and
permission data, submits the backend-required logout refresh/session fields,
labels its dashboard from the assigned role, provides a paginated notification
inbox with unread filtering and server-verified mark-read, and exposes system
health only for `PLATFORM_MANAGE`, `BACKUP_MANAGE`, or `AUDIT_READ`.

The second JavaFX batch adds backend-loaded VTU scheme/version selection,
validated multi-subject simulator input, and the backend calculation result.
Neither client calculates SGPA locally or ships with sample student marks.

Vaadin batch 7 adds `GET /api/v1/announcements/my-feed` and the backend
recipient-checked `POST /api/v1/announcements/{id}/read` workflow. The view
supports pagination, search, and acknowledgement when required, while
discarding author and college identifiers from displayed feed data.

JavaFX batch 3 adds the permission-gated self-profile and verified-parent
routes (`GET /api/v1/students/me` and `/api/v1/students/parent/linked`).
Parent-facing rows are restricted to academic summary fields and omit
student, guardian, and contact identifiers.

JavaFX batch 4 consumes the mentor-scoped `/api/v1/mentors/my-mentees`
endpoint only when `STUDENT_READ_MENTEES` is present and filters the displayed
rows to assignment/student summary fields.

JavaFX batch 5 uses the recipient-filtered announcement feed and read/
acknowledgement endpoints, with paginated results and a display-field
whitelist matching the Vaadin feed.

JavaFX batch 6 adds `/api/v1/audit-logs` only for `AUDIT_READ`; the client
displays timestamp, actor username, action, entity type, and approval status,
excluding raw audit payloads, IP addresses, and session details.

## Backend gaps that block complete workflows

- Role-specific dashboards/aggregates for principal, registrar, HOD, faculty,
  mentor, and parent are not exposed; the existing summary only has college,
  student, and personal scope branches.
- Several write-only APIs lack list/detail operations (subject catalog and
  allocations; attendance sessions; hostel allocations/complaints; sports
  events and companies).
- Some management records cannot be updated/deleted through the REST API
  (students, programme details, campus/office/classroom records).
- There is no service-request handling queue, generic report/PDF export, or
  hall-ticket PDF endpoint.
- The system-health controller currently sets `backupDirectoryConfigured` to
  true unconditionally (`Files.exists(...) || true`); the frontend must not
  present that field as a verified health result until the backend is fixed.
- Finance, hostel, and other student-specific reads require identifiers while
  some controller methods only declare `isAuthenticated()`; frontend scoping
  alone cannot prove relationship authorization. Do not expose arbitrary-ID
  selectors unless the backend confirms the requested record is authorized.
- Department listing takes a caller-supplied `collegeId` but only checks
  `canReadCollegeStructure()`; department creation checks
  `DEPARTMENT_MANAGE_ALL` without binding the request's `collegeId` to the
  caller's assignment. Do not add department list/create controls until those
  APIs enforce the caller's college scope server-side.
- Most corresponding JavaFX management workflows remain unimplemented.
  Desktop work must consume only the REST operations above and share the same
  authorization boundaries.
