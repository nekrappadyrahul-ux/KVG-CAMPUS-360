-- =============================================================================
-- KVG CAMPUS 360 - Initial RBAC Roles & KVGCE Base Institutional Metadata
-- Flyway Migration V2 (Production-safe: NO demo passwords or synthetic people)
-- =============================================================================

INSERT INTO colleges (code, name, short_name, affiliated_university, city, district, state)
VALUES (
    'KVGCE',
    'K.V.G. College of Engineering',
    'KVGCE Sullia',
    'Visvesvaraya Technological University (VTU), Belagavi',
    'Sullia',
    'Dakshina Kannada',
    'Karnataka'
);

INSERT INTO roles (code, name, description, is_system_role, scope_type) VALUES
('SUPER_ADMIN', 'Super Administrator', 'Technical platform authority; manages global settings, security, backups, and audit logs', TRUE, 'PLATFORM'),
('COLLEGE_MANAGEMENT', 'College Management', 'Institutional governance and executive oversight', TRUE, 'COLLEGE'),
('PRINCIPAL', 'Principal', 'Highest college-level academic and administrative authority', TRUE, 'COLLEGE'),
('VICE_PRINCIPAL', 'Vice Principal', 'Senior college leadership deputy', TRUE, 'COLLEGE'),
('REGISTRAR', 'Registrar / College Administrator', 'Manages college configuration, staff, students, departments, and academic years', TRUE, 'COLLEGE'),
('ADMIN_OFFICER', 'Administrative Officer', 'Administrative office operations and records', TRUE, 'OFFICE'),
('DEAN_ACADEMICS', 'Dean / Academic Coordinator', 'Monitors departments, academic schedules, and teaching assignments', TRUE, 'COLLEGE'),
('HOD', 'Head of Department', 'Manages assigned department faculty, mentors, attendance, marks, and labs', TRUE, 'DEPARTMENT'),
('EXAM_CONTROLLER', 'Examination Controller / Officer', 'Manages exam schedules, halls, seating, hall tickets, results, and backlogs', TRUE, 'COLLEGE'),
('EXAM_STAFF', 'Examination Section Staff', 'Supports examination operations under Examination Controller', TRUE, 'OFFICE'),
('ACCOUNTS_OFFICER', 'Accounts Officer', 'Manages fee structures, invoices, payments, receipts, scholarships, and refunds', TRUE, 'OFFICE'),
('ADMISSION_OFFICER', 'Admission Officer', 'Manages admission applications, quotas, eligibility, and registration', TRUE, 'OFFICE'),
('FACULTY', 'Faculty / Teacher', 'Manages assigned classes, subjects, attendance, and IA marks', TRUE, 'CLASS'),
('CLASS_COORDINATOR', 'Class Coordinator', 'Coordinates class-level academic activities', TRUE, 'CLASS'),
('MENTOR', 'Class Mentor', 'Monitors assigned student group, generates report cards, and communicates with parents', TRUE, 'CLASS'),
('HOSTEL_WARDEN', 'Hostel Warden', 'Manages boys or girls hostel blocks, rooms, beds, leave, mess, and complaints', TRUE, 'OFFICE'),
('LIBRARIAN', 'Librarian', 'Manages books, digital resources, issues, returns, reservations, and fines', TRUE, 'OFFICE'),
('LAB_INCHARGE', 'Laboratory In-Charge', 'Manages departmental laboratory equipment, calibration, and practical records', TRUE, 'DEPARTMENT'),
('PLACEMENT_OFFICER', 'Placement Officer', 'Manages companies, placement drives, eligibility, internships, and offers', TRUE, 'OFFICE'),
('SPORTS_COORDINATOR', 'Sports Coordinator', 'Manages sports categories, teams, events, and achievements', TRUE, 'OFFICE'),
('RESEARCH_COORDINATOR', 'Research Coordinator', 'Coordinates research cells, publications, and Ph.D. activities', TRUE, 'COLLEGE'),
('IQAC_COORDINATOR', 'IQAC Coordinator', 'Internal Quality Assurance Cell monitoring and accreditation reporting', TRUE, 'COLLEGE'),
('TRANSPORT_COORDINATOR', 'Transport Coordinator', 'Manages campus transport routes and requests', TRUE, 'OFFICE'),
('IT_ADMIN', 'IT Administrator', 'Manages IT infrastructure and support requests', TRUE, 'OFFICE'),
('STUDENT', 'Student', 'Self-service access to own attendance, marks, SGPA/CGPA, timetable, fees, and notices', TRUE, 'SELF'),
('PARENT', 'Parent / Guardian', 'Read-only access to verified linked student academics, attendance, report cards, and fees', TRUE, 'LINKED_STUDENT'),
('AUDITOR', 'Auditor', 'Read-only audit log and compliance review access', TRUE, 'COLLEGE'),
('READ_ONLY_USER', 'Read-Only Institutional User', 'Restricted read-only institutional view', TRUE, 'COLLEGE');

INSERT INTO permissions (code, module_name, description) VALUES
('PLATFORM_MANAGE', 'PLATFORM', 'Manage platform-wide settings and security policies'),
('AUDIT_READ', 'AUDIT', 'View immutable system audit logs'),
('BACKUP_MANAGE', 'SYSTEM', 'Trigger and inspect database backups and restores'),
('COLLEGE_MANAGE', 'INSTITUTION', 'Configure colleges, departments, programmes, and academic years'),
('DEPARTMENT_MANAGE_ALL', 'DEPARTMENT', 'Manage all departments'),
('DEPARTMENT_MANAGE_OWN', 'DEPARTMENT', 'Manage assigned department only'),
('HOD_APPOINT_APPROVE', 'STAFF', 'Approve HOD appointments and replacements'),
('STAFF_MANAGE', 'STAFF', 'Onboard, update, transfer, and deactivate staff'),
('STAFF_READ_DEPARTMENT', 'STAFF', 'View staff within assigned department'),
('STUDENT_MANAGE', 'STUDENT', 'Admit, register, update, and promote students'),
('STUDENT_READ_MENTEES', 'STUDENT', 'View assigned mentees only'),
('STUDENT_READ_OWN', 'STUDENT', 'View own student profile and academic data'),
('PARENT_READ_LINKED', 'PARENT', 'View verified linked student records only'),
('ATTENDANCE_MARK', 'ATTENDANCE', 'Mark attendance for assigned classes/subjects'),
('ATTENDANCE_CORRECT_APPROVE', 'ATTENDANCE', 'Approve attendance correction requests'),
('MARKS_ENTER_ASSIGNED', 'ASSESSMENT', 'Enter IA/assessment marks for assigned subjects'),
('MARKS_APPROVE_DEPARTMENT', 'ASSESSMENT', 'Review and approve department marks'),
('RESULTS_PUBLISH', 'EXAMINATION', 'Lock and publish official examination results'),
('VTU_SCHEME_CONFIGURE', 'ACADEMICS', 'Configure and verify VTU schemes, regulations, and grade scales'),
('REPORT_CARD_GENERATE', 'REPORTING', 'Generate versioned PDF report cards for assigned students'),
('WHATSAPP_NOTIFY', 'COMMUNICATION', 'Send report card notifications via approved WhatsApp channel'),
('ANNOUNCEMENT_PUBLISH_COLLEGE', 'COMMUNICATION', 'Publish college-wide announcements'),
('ANNOUNCEMENT_PUBLISH_SCOPED', 'COMMUNICATION', 'Publish announcements within permitted department/section scope'),
('EXAM_MANAGE', 'EXAMINATION', 'Manage exam schedules, halls, seating, invigilators, and hall tickets'),
('FINANCE_MANAGE', 'FINANCE', 'Manage fee structures, invoices, payments, receipts, and refunds'),
('HOSTEL_MANAGE', 'HOSTEL', 'Manage hostel rooms, beds, allocations, mess, and complaints'),
('LIBRARY_MANAGE', 'LIBRARY', 'Manage book catalogue, issues, returns, and fines'),
('LAB_MANAGE', 'LABORATORY', 'Manage lab equipment inventory and maintenance'),
('PLACEMENT_MANAGE', 'PLACEMENT', 'Manage placement drives, companies, and offers'),
('SPORTS_MANAGE', 'SPORTS', 'Manage sports events, teams, and achievements'),
('SERVICE_REQUEST_HANDLE', 'CAMPUS', 'Handle student complaints and campus service requests');

-- Initial VTU Schemes (mark regulation rules as AWAITING_VERIFICATION until admin uploads official circulars)
INSERT INTO schemes (code, name, effective_from_year) VALUES
('VTU-2010', 'VTU 2010 Scheme', 2010),
('VTU-2015', 'VTU 2015 CBCS Scheme', 2015),
('VTU-2017', 'VTU 2017 CBCS Scheme', 2017),
('VTU-2018', 'VTU 2018 CBCS Scheme', 2018),
('VTU-2021', 'VTU 2021 NEP Scheme', 2021),
('VTU-2022', 'VTU 2022 Outcome-Based Education Scheme', 2022),
('VTU-2025', 'VTU 2025 Scheme', 2025);
