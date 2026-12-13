-- =============================================================================
-- KVG CAMPUS 360 - Role to Permission Seed Mappings
-- Flyway Migration V3
-- =============================================================================

-- SUPER_ADMIN receives all technical/platform permissions (and platform management)
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SUPER_ADMIN'
  AND p.code IN (
    'PLATFORM_MANAGE','AUDIT_READ','BACKUP_MANAGE','COLLEGE_MANAGE',
    'DEPARTMENT_MANAGE_ALL','HOD_APPOINT_APPROVE','STAFF_MANAGE',
    'STUDENT_MANAGE','VTU_SCHEME_CONFIGURE','ANNOUNCEMENT_PUBLISH_COLLEGE'
  );

-- PRINCIPAL: college-wide oversight, approvals, announcements, reports (not technical platform backups)
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PRINCIPAL'
  AND p.code IN (
    'HOD_APPOINT_APPROVE','STAFF_READ_DEPARTMENT','ANNOUNCEMENT_PUBLISH_COLLEGE',
    'ATTENDANCE_CORRECT_APPROVE','MARKS_APPROVE_DEPARTMENT','AUDIT_READ'
  );

-- REGISTRAR: manages institution structure, staff, students, departments
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'REGISTRAR'
  AND p.code IN (
    'COLLEGE_MANAGE','DEPARTMENT_MANAGE_ALL','STAFF_MANAGE','STUDENT_MANAGE',
    'ANNOUNCEMENT_PUBLISH_COLLEGE','VTU_SCHEME_CONFIGURE'
  );

-- DEAN_ACADEMICS
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'DEAN_ACADEMICS'
  AND p.code IN ('STAFF_READ_DEPARTMENT','MARKS_APPROVE_DEPARTMENT','ANNOUNCEMENT_PUBLISH_SCOPED');

-- HOD: department-scoped management
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'HOD'
  AND p.code IN (
    'DEPARTMENT_MANAGE_OWN','STAFF_READ_DEPARTMENT','ATTENDANCE_CORRECT_APPROVE',
    'MARKS_APPROVE_DEPARTMENT','ANNOUNCEMENT_PUBLISH_SCOPED','LAB_MANAGE'
  );

-- FACULTY
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'FACULTY'
  AND p.code IN ('ATTENDANCE_MARK','MARKS_ENTER_ASSIGNED','ANNOUNCEMENT_PUBLISH_SCOPED');

-- MENTOR
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'MENTOR'
  AND p.code IN ('STUDENT_READ_MENTEES','REPORT_CARD_GENERATE','WHATSAPP_NOTIFY','ANNOUNCEMENT_PUBLISH_SCOPED');

-- EXAM_CONTROLLER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'EXAM_CONTROLLER'
  AND p.code IN ('EXAM_MANAGE','RESULTS_PUBLISH','VTU_SCHEME_CONFIGURE','ANNOUNCEMENT_PUBLISH_SCOPED');

-- ACCOUNTS_OFFICER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ACCOUNTS_OFFICER'
  AND p.code IN ('FINANCE_MANAGE','ANNOUNCEMENT_PUBLISH_SCOPED');

-- ADMISSION_OFFICER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ADMISSION_OFFICER'
  AND p.code IN ('STUDENT_MANAGE');

-- HOSTEL_WARDEN
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'HOSTEL_WARDEN'
  AND p.code IN ('HOSTEL_MANAGE','ANNOUNCEMENT_PUBLISH_SCOPED');

-- LIBRARIAN
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'LIBRARIAN'
  AND p.code IN ('LIBRARY_MANAGE');

-- LAB_INCHARGE
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'LAB_INCHARGE'
  AND p.code IN ('LAB_MANAGE');

-- PLACEMENT_OFFICER
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PLACEMENT_OFFICER'
  AND p.code IN ('PLACEMENT_MANAGE','ANNOUNCEMENT_PUBLISH_SCOPED');

-- SPORTS_COORDINATOR
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SPORTS_COORDINATOR'
  AND p.code IN ('SPORTS_MANAGE','ANNOUNCEMENT_PUBLISH_SCOPED');

-- STUDENT
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'STUDENT'
  AND p.code IN ('STUDENT_READ_OWN');

-- PARENT
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PARENT'
  AND p.code IN ('PARENT_READ_LINKED');

-- AUDITOR
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'AUDITOR'
  AND p.code IN ('AUDIT_READ');
