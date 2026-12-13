-- =============================================================================
-- KVG CAMPUS 360 - Baseline Relational Schema (MySQL 8.0+)
-- Flyway Migration V1
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. IDENTITY & ACCESS CONTROL
-- -----------------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    account_status ENUM('PENDING_ACTIVATION','ACTIVE','LOCKED','SUSPENDED','DEACTIVATED') NOT NULL DEFAULT 'PENDING_ACTIVATION',
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until DATETIME NULL,
    last_login_at DATETIME NULL,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    updated_by BIGINT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    is_system_role BOOLEAN NOT NULL DEFAULT FALSE,
    scope_type ENUM('PLATFORM','COLLEGE','DEPARTMENT','OFFICE','CLASS','SELF','LINKED_STUDENT') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(120) NOT NULL UNIQUE,
    module_name VARCHAR(64) NOT NULL,
    description VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(id),
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. INSTITUTIONAL STRUCTURE
-- -----------------------------------------------------------------------------
CREATE TABLE colleges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    short_name VARCHAR(64) NOT NULL,
    affiliated_university VARCHAR(255) NOT NULL DEFAULT 'Visvesvaraya Technological University (VTU), Belagavi',
    address_line VARCHAR(500) NULL,
    city VARCHAR(100) NULL,
    district VARCHAR(100) NULL,
    state VARCHAR(100) NULL,
    postal_code VARCHAR(20) NULL,
    email VARCHAR(180) NULL,
    phone VARCHAR(40) NULL,
    website VARCHAR(255) NULL,
    logo_path VARCHAR(500) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    updated_by BIGINT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE campuses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(180) NOT NULL,
    location_details VARCHAR(500) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_campus_code (college_id, code),
    CONSTRAINT fk_campus_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    department_type ENUM('ACADEMIC','BASIC_SCIENCE','MANAGEMENT','RESEARCH','ADMINISTRATIVE') NOT NULL DEFAULT 'ACADEMIC',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    archived_at DATETIME NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    updated_by BIGINT NULL,
    UNIQUE KEY uk_dept_college_code (college_id, code),
    CONSTRAINT fk_dept_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE offices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    office_type VARCHAR(64) NOT NULL,
    email VARCHAR(180) NULL,
    phone VARCHAR(40) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_office_code (college_id, code),
    CONSTRAINT fk_office_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE programmes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    level ENUM('UG','PG','MBA','PHD','DIPLOMA') NOT NULL,
    duration_years INT NOT NULL,
    total_semesters INT NOT NULL,
    intake_capacity INT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_prog_code (college_id, code),
    CONSTRAINT fk_prog_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_prog_dept FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE academic_years (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    year_label VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE KEY uk_acad_year (college_id, year_label),
    CONSTRAINT fk_ay_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE semesters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    programme_id BIGINT NOT NULL,
    semester_number INT NOT NULL,
    term_type ENUM('ODD','EVEN','SUMMER') NOT NULL,
    start_date DATE NULL,
    end_date DATE NULL,
    status ENUM('PLANNED','ACTIVE','COMPLETED','ARCHIVED') NOT NULL DEFAULT 'PLANNED',
    UNIQUE KEY uk_sem_prog (academic_year_id, programme_id, semester_number),
    CONSTRAINT fk_sem_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_sem_prog FOREIGN KEY (programme_id) REFERENCES programmes(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    programme_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_number INT NOT NULL,
    section_code VARCHAR(16) NOT NULL,
    batch_label VARCHAR(32) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_section (department_id, programme_id, academic_year_id, semester_number, section_code),
    CONSTRAINT fk_sec_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_sec_prog FOREIGN KEY (programme_id) REFERENCES programmes(id),
    CONSTRAINT fk_sec_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE classrooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    campus_id BIGINT NULL,
    room_code VARCHAR(40) NOT NULL,
    building_name VARCHAR(120) NULL,
    floor_label VARCHAR(32) NULL,
    capacity INT NOT NULL,
    room_type ENUM('LECTURE','SEMINAR','EXAM_HALL','AUDITORIUM') NOT NULL DEFAULT 'LECTURE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_room_code (college_id, room_code),
    CONSTRAINT fk_room_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_room_campus FOREIGN KEY (campus_id) REFERENCES campuses(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE laboratories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    building_room VARCHAR(80) NULL,
    capacity INT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_lab_code (department_id, code),
    CONSTRAINT fk_lab_dept FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    college_id BIGINT NULL,
    department_id BIGINT NULL,
    office_id BIGINT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id),
    CONSTRAINT fk_ur_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_ur_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_ur_office FOREIGN KEY (office_id) REFERENCES offices(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    family_id VARCHAR(64) NOT NULL,
    expires_at DATETIME NOT NULL,
    revoked_at DATETIME NULL,
    replaced_by_token_id BIGINT NULL,
    ip_address VARCHAR(64) NULL,
    user_agent VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rt_user (user_id),
    INDEX idx_rt_family (family_id),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE login_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_token_id VARCHAR(120) NOT NULL UNIQUE,
    client_type ENUM('WEB_VAADIN','DESKTOP_JAVAFX','API_CLIENT') NOT NULL,
    ip_address VARCHAR(64) NULL,
    user_agent VARCHAR(500) NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_activity_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at DATETIME NULL,
    CONSTRAINT fk_ls_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at DATETIME NOT NULL,
    used_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. STAFF & ORGANIZATIONAL HIERARCHY
-- -----------------------------------------------------------------------------
CREATE TABLE designations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    title VARCHAR(150) NOT NULL,
    staff_category ENUM('TEACHING','NON_TEACHING','TECHNICAL','LAB_ASSISTANT','ADMINISTRATIVE','HOSTEL','LIBRARY','SPORTS','MAINTENANCE','CONTRACT','VISITING') NOT NULL,
    hierarchy_rank INT NOT NULL DEFAULT 100,
    UNIQUE KEY uk_desig_code (college_id, code),
    CONSTRAINT fk_desig_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE employees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL UNIQUE,
    college_id BIGINT NOT NULL,
    employee_code VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(200) NOT NULL,
    gender VARCHAR(32) NULL,
    official_email VARCHAR(180) NOT NULL,
    personal_phone VARCHAR(30) NULL,
    emergency_contact VARCHAR(100) NULL,
    joining_date DATE NOT NULL,
    employment_type ENUM('PERMANENT','PROBATION','CONTRACT','VISITING','ADHOC') NOT NULL,
    staff_category ENUM('TEACHING','NON_TEACHING','TECHNICAL','LAB_ASSISTANT','ADMINISTRATIVE','HOSTEL','LIBRARY','SPORTS','MAINTENANCE','CONTRACT','VISITING') NOT NULL,
    employment_status ENUM('NEW','ACTIVE','ON_LEAVE','SUSPENDED','TRANSFERRED','RESIGNED','RETIRED','DEACTIVATED') NOT NULL DEFAULT 'NEW',
    current_designation_id BIGINT NULL,
    current_department_id BIGINT NULL,
    current_office_id BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    updated_by BIGINT NULL,
    INDEX idx_emp_dept (current_department_id),
    INDEX idx_emp_status (employment_status),
    CONSTRAINT fk_emp_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_emp_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_emp_desig FOREIGN KEY (current_designation_id) REFERENCES designations(id),
    CONSTRAINT fk_emp_dept FOREIGN KEY (current_department_id) REFERENCES departments(id),
    CONSTRAINT fk_emp_office FOREIGN KEY (current_office_id) REFERENCES offices(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE staff_profiles (
    employee_id BIGINT PRIMARY KEY,
    photo_path VARCHAR(500) NULL,
    qualification VARCHAR(255) NULL,
    specialization VARCHAR(255) NULL,
    years_of_experience DECIMAL(4,1) NULL,
    address_line VARCHAR(500) NULL,
    city VARCHAR(100) NULL,
    state VARCHAR(100) NULL,
    postal_code VARCHAR(20) NULL,
    bio TEXT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sp_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE employment_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    designation_id BIGINT NOT NULL,
    department_id BIGINT NULL,
    office_id BIGINT NULL,
    employment_status VARCHAR(40) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    remarks VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    CONSTRAINT fk_er_emp FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_er_desig FOREIGN KEY (designation_id) REFERENCES designations(id),
    CONSTRAINT fk_er_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_er_office FOREIGN KEY (office_id) REFERENCES offices(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reporting_relationships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    manager_employee_id BIGINT NOT NULL,
    relationship_type ENUM('PRIMARY','SECONDARY') NOT NULL DEFAULT 'PRIMARY',
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    CONSTRAINT fk_rr_emp FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_rr_mgr FOREIGN KEY (manager_employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE department_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    assignment_role VARCHAR(100) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_da_emp FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_da_dept FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE staff_transfers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    from_department_id BIGINT NULL,
    to_department_id BIGINT NULL,
    from_office_id BIGINT NULL,
    to_office_id BIGINT NULL,
    transfer_type ENUM('INTERDEPARTMENTAL','PROMOTION','DESIGNATION_CHANGE','RESPONSIBILITY_CHANGE','RESIGNATION','RETIREMENT') NOT NULL,
    effective_date DATE NOT NULL,
    reason VARCHAR(500) NULL,
    approval_status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    approved_by BIGINT NULL,
    approved_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    CONSTRAINT fk_st_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE staff_appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    appointment_type VARCHAR(80) NOT NULL,
    department_id BIGINT NULL,
    office_id BIGINT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    approval_status ENUM('PENDING','APPROVED','REJECTED','CLOSED') NOT NULL DEFAULT 'PENDING',
    approved_by BIGINT NULL,
    approved_at DATETIME NULL,
    remarks VARCHAR(500) NULL,
    CONSTRAINT fk_sa_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hod_appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    active_lock TINYINT GENERATED ALWAYS AS (IF(is_active, 1, NULL)) VIRTUAL,
    approval_status ENUM('PENDING','APPROVED','REJECTED','ENDED') NOT NULL DEFAULT 'PENDING',
    approved_by BIGINT NULL,
    approved_at DATETIME NULL,
    remarks VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    UNIQUE KEY uk_one_active_hod_per_dept (department_id, active_lock),
    CONSTRAINT fk_hod_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_hod_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE staff_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    document_type VARCHAR(80) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(120) NULL,
    checksum_sha256 VARCHAR(64) NULL,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    uploaded_by BIGINT NULL,
    CONSTRAINT fk_sdoc_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. VTU SCHEMES, REGULATIONS, COURSES & SUBJECTS
-- -----------------------------------------------------------------------------
CREATE TABLE schemes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    university VARCHAR(120) NOT NULL DEFAULT 'VTU Belagavi',
    effective_from_year INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE scheme_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scheme_id BIGINT NOT NULL,
    version_code VARCHAR(40) NOT NULL,
    effective_date DATE NOT NULL,
    verification_status ENUM('AWAITING_VERIFICATION','VERIFIED','DEPRECATED') NOT NULL DEFAULT 'AWAITING_VERIFICATION',
    official_source_reference VARCHAR(500) NULL,
    source_document_path VARCHAR(500) NULL,
    cie_max_marks INT NULL,
    see_max_marks INT NULL,
    min_cie_percent DECIMAL(5,2) NULL,
    min_see_percent DECIMAL(5,2) NULL,
    min_total_percent DECIMAL(5,2) NULL,
    percentage_formula_type ENUM('CGPA_TIMES_10','CGPA_MINUS_0_75_TIMES_10','CUSTOM') NOT NULL DEFAULT 'CGPA_TIMES_10',
    include_failed_in_sgpa_denominator BOOLEAN NOT NULL DEFAULT TRUE,
    first_year_max_failed_credits INT NULL,
    max_duration_regular_years INT NULL,
    max_duration_lateral_years INT NULL,
    min_attendance_percent DECIMAL(5,2) NULL,
    approved_by BIGINT NULL,
    approved_at DATETIME NULL,
    UNIQUE KEY uk_scheme_ver (scheme_id, version_code),
    CONSTRAINT fk_sv_scheme FOREIGN KEY (scheme_id) REFERENCES schemes(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE regulations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scheme_version_id BIGINT NOT NULL,
    rule_key VARCHAR(100) NOT NULL,
    rule_value_json JSON NOT NULL,
    description VARCHAR(500) NULL,
    verification_status ENUM('AWAITING_VERIFICATION','VERIFIED') NOT NULL DEFAULT 'AWAITING_VERIFICATION',
    circular_reference VARCHAR(255) NULL,
    UNIQUE KEY uk_reg_rule (scheme_version_id, rule_key),
    CONSTRAINT fk_reg_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE courses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scheme_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    course_code VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    course_type ENUM('THEORY','LAB','INTEGRATED','PROJECT','MINI_PROJECT','COMMUNITY_PROJECT','INTERNSHIP','SEMINAR','MANDATORY_NON_CREDIT','ELECTIVE','OPEN_ELECTIVE','AUDIT') NOT NULL,
    UNIQUE KEY uk_course_scheme_code (scheme_id, course_code),
    CONSTRAINT fk_course_scheme FOREIGN KEY (scheme_id) REFERENCES schemes(id),
    CONSTRAINT fk_course_dept FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE subjects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    programme_id BIGINT NOT NULL,
    semester_number INT NOT NULL,
    subject_code VARCHAR(40) NOT NULL,
    subject_name VARCHAR(255) NOT NULL,
    cie_max INT NOT NULL DEFAULT 50,
    see_max INT NOT NULL DEFAULT 50,
    is_zero_credit BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_subj_prog_sem (programme_id, semester_number, subject_code),
    CONSTRAINT fk_subj_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_subj_prog FOREIGN KEY (programme_id) REFERENCES programmes(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE subject_credits (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subject_id BIGINT NOT NULL,
    scheme_version_id BIGINT NOT NULL,
    credits DECIMAL(4,2) NOT NULL,
    lecture_hours INT NOT NULL DEFAULT 0,
    tutorial_hours INT NOT NULL DEFAULT 0,
    practical_hours INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sc_subj_sv (subject_id, scheme_version_id),
    CONSTRAINT fk_sc_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_sc_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE subject_allocations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subject_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    allocation_role ENUM('PRIMARY_FACULTY','CO_FACULTY','LAB_INCHARGE') NOT NULL DEFAULT 'PRIMARY_FACULTY',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_subja_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_subja_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_subja_emp FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_subja_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE prerequisites (
    subject_id BIGINT NOT NULL,
    prerequisite_subject_id BIGINT NOT NULL,
    PRIMARY KEY (subject_id, prerequisite_subject_id),
    CONSTRAINT fk_pre_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_pre_req FOREIGN KEY (prerequisite_subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE course_equivalences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    old_course_id BIGINT NOT NULL,
    new_course_id BIGINT NOT NULL,
    effective_from DATE NOT NULL,
    circular_reference VARCHAR(255) NULL,
    CONSTRAINT fk_ce_old FOREIGN KEY (old_course_id) REFERENCES courses(id),
    CONSTRAINT fk_ce_new FOREIGN KEY (new_course_id) REFERENCES courses(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE syllabus_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subject_id BIGINT NOT NULL,
    version_label VARCHAR(40) NOT NULL,
    syllabus_document_path VARCHAR(500) NULL,
    summary TEXT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_syv_subj FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. STUDENTS, GUARDIANS, ADMISSIONS & MENTORING
-- -----------------------------------------------------------------------------
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL UNIQUE,
    college_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    programme_id BIGINT NOT NULL,
    scheme_id BIGINT NOT NULL,
    admission_number VARCHAR(64) NOT NULL UNIQUE,
    usn VARCHAR(32) NULL UNIQUE,
    full_name VARCHAR(200) NOT NULL,
    date_of_birth DATE NULL,
    official_email VARCHAR(180) NULL,
    phone VARCHAR(30) NULL,
    emergency_contact VARCHAR(100) NULL,
    address_line VARCHAR(500) NULL,
    blood_group VARCHAR(10) NULL,
    photo_path VARCHAR(500) NULL,
    admission_year INT NOT NULL,
    entry_type ENUM('REGULAR','LATERAL') NOT NULL DEFAULT 'REGULAR',
    admission_category VARCHAR(64) NULL,
    admission_quota ENUM('KCET','COMEDK','MANAGEMENT','SNQ','NRI','OTHER') NULL,
    current_semester INT NOT NULL DEFAULT 1,
    current_section_id BIGINT NULL,
    student_status ENUM('APPLICANT','ADMITTED','ACTIVE','ON_LEAVE','DETAINED','GRADUATED','DISCONTINUED','TRANSFERRED') NOT NULL DEFAULT 'ACTIVE',
    hostel_resident BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    updated_by BIGINT NULL,
    INDEX idx_stu_dept_sem (department_id, current_semester),
    INDEX idx_stu_section (current_section_id),
    CONSTRAINT fk_stu_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_stu_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_stu_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_stu_prog FOREIGN KEY (programme_id) REFERENCES programmes(id),
    CONSTRAINT fk_stu_scheme FOREIGN KEY (scheme_id) REFERENCES schemes(id),
    CONSTRAINT fk_stu_sec FOREIGN KEY (current_section_id) REFERENCES sections(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE guardians (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL UNIQUE,
    full_name VARCHAR(200) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    whatsapp_number VARCHAR(30) NULL,
    email VARCHAR(180) NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    communication_consent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_grd_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_guardians (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    guardian_id BIGINT NOT NULL,
    relationship ENUM('FATHER','MOTHER','GUARDIAN','OTHER') NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    can_view_academics BOOLEAN NOT NULL DEFAULT TRUE,
    can_view_fees BOOLEAN NOT NULL DEFAULT TRUE,
    can_receive_reports BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_sg (student_id, guardian_id),
    CONSTRAINT fk_sg_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_sg_guardian FOREIGN KEY (guardian_id) REFERENCES guardians(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    application_number VARCHAR(64) NOT NULL UNIQUE,
    student_id BIGINT NULL,
    applicant_name VARCHAR(200) NOT NULL,
    programme_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    quota ENUM('KCET','COMEDK','MANAGEMENT','SNQ','NRI','OTHER') NOT NULL,
    eligibility_verified BOOLEAN NOT NULL DEFAULT FALSE,
    status ENUM('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','ENROLLED') NOT NULL DEFAULT 'SUBMITTED',
    reviewed_by BIGINT NULL,
    approved_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_adm_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_adm_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_adm_prog FOREIGN KEY (programme_id) REFERENCES programmes(id),
    CONSTRAINT fk_adm_dept FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE enrolments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    enrolment_status ENUM('REGISTERED','DROPPED','COMPLETED','BACKLOG_ATTEMPT') NOT NULL DEFAULT 'REGISTERED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_enrol (student_id, semester_id, subject_id),
    CONSTRAINT fk_enr_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_enr_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_enr_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_enr_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_enr_subj FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    document_type VARCHAR(80) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    checksum_sha256 VARCHAR(64) NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_studoc_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    old_status VARCHAR(40) NULL,
    new_status VARCHAR(40) NOT NULL,
    reason VARCHAR(500) NULL,
    changed_by BIGINT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ssh_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE mentor_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    mentor_employee_id BIGINT NOT NULL,
    section_id BIGINT NULL,
    academic_year_id BIGINT NOT NULL,
    assignment_type ENUM('PRIMARY','CO_MENTOR') NOT NULL DEFAULT 'PRIMARY',
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_by BIGINT NULL,
    INDEX idx_ma_mentor (mentor_employee_id, active),
    CONSTRAINT fk_ma_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_ma_emp FOREIGN KEY (mentor_employee_id) REFERENCES employees(id),
    CONSTRAINT fk_ma_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_ma_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. ATTENDANCE
-- -----------------------------------------------------------------------------
CREATE TABLE class_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    faculty_employee_id BIGINT NOT NULL,
    classroom_id BIGINT NULL,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    hours_count DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    topic_covered VARCHAR(500) NULL,
    submitted_at DATETIME NULL,
    CONSTRAINT fk_cs_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_cs_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_cs_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_cs_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_cs_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_cs_emp FOREIGN KEY (faculty_employee_id) REFERENCES employees(id),
    CONSTRAINT fk_cs_room FOREIGN KEY (classroom_id) REFERENCES classrooms(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE attendance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    class_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status ENUM('PRESENT','ABSENT','LATE','ON_DUTY','MEDICAL_LEAVE','APPROVED_LEAVE') NOT NULL,
    marked_by BIGINT NOT NULL,
    marked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_att_session_stu (class_session_id, student_id),
    INDEX idx_att_stu (student_id),
    CONSTRAINT fk_att_cs FOREIGN KEY (class_session_id) REFERENCES class_sessions(id),
    CONSTRAINT fk_att_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE attendance_corrections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    attendance_record_id BIGINT NOT NULL,
    old_status VARCHAR(32) NOT NULL,
    new_status VARCHAR(32) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    requested_by BIGINT NOT NULL,
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_ac_ar FOREIGN KEY (attendance_record_id) REFERENCES attendance_records(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE attendance_approvals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    correction_id BIGINT NOT NULL,
    approver_user_id BIGINT NOT NULL,
    decision ENUM('APPROVED','REJECTED') NOT NULL,
    remarks VARCHAR(500) NULL,
    decided_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_aa_corr FOREIGN KEY (correction_id) REFERENCES attendance_corrections(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. ASSESSMENTS, MARKS, GRADING & VTU RESULTS
-- -----------------------------------------------------------------------------
CREATE TABLE assessments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    assessment_type ENUM('IA_1','IA_2','IA_3','ASSIGNMENT','QUIZ','LAB','PRACTICAL','PROJECT','SEMINAR','VIVA','RETEST','SEE') NOT NULL,
    title VARCHAR(150) NOT NULL,
    max_marks DECIMAL(6,2) NOT NULL,
    weightage_percent DECIMAL(5,2) NULL,
    assessment_date DATE NULL,
    lock_status ENUM('OPEN','LOCKED','PUBLISHED') NOT NULL DEFAULT 'OPEN',
    created_by BIGINT NULL,
    CONSTRAINT fk_asm_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_asm_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_asm_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_asm_subj FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE assessment_components (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    component_name VARCHAR(120) NOT NULL,
    max_marks DECIMAL(6,2) NOT NULL,
    CONSTRAINT fk_acomp_asm FOREIGN KEY (assessment_id) REFERENCES assessments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE marks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    obtained_marks DECIMAL(6,2) NULL,
    is_absent BOOLEAN NOT NULL DEFAULT FALSE,
    remarks VARCHAR(255) NULL,
    approval_state ENUM('DRAFT','SUBMITTED','HOD_APPROVED','LOCKED','PUBLISHED') NOT NULL DEFAULT 'DRAFT',
    entered_by BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_marks (assessment_id, student_id),
    CONSTRAINT fk_mrk_asm FOREIGN KEY (assessment_id) REFERENCES assessments(id),
    CONSTRAINT fk_mrk_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE marks_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    mark_id BIGINT NOT NULL,
    old_marks DECIMAL(6,2) NULL,
    new_marks DECIMAL(6,2) NULL,
    old_state VARCHAR(32) NULL,
    new_state VARCHAR(32) NOT NULL,
    reason VARCHAR(500) NULL,
    changed_by BIGINT NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mh_mark FOREIGN KEY (mark_id) REFERENCES marks(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grade_scales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scheme_version_id BIGINT NOT NULL,
    grade_letter VARCHAR(8) NOT NULL,
    min_percent DECIMAL(5,2) NOT NULL,
    max_percent DECIMAL(5,2) NOT NULL,
    grade_point DECIMAL(4,2) NOT NULL,
    is_pass BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_gs (scheme_version_id, grade_letter),
    CONSTRAINT fk_gs_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grades (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    scheme_version_id BIGINT NOT NULL,
    cie_marks DECIMAL(6,2) NULL,
    see_marks DECIMAL(6,2) NULL,
    total_marks DECIMAL(6,2) NULL,
    grade_letter VARCHAR(8) NOT NULL,
    grade_point DECIMAL(4,2) NOT NULL,
    credits DECIMAL(4,2) NOT NULL,
    result_status ENUM('PASS','F','AB','NE','DX','NS','NP') NOT NULL,
    attempt_number INT NOT NULL DEFAULT 1,
    published_at DATETIME NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_grd_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_grd_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_grd_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_grd_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    scheme_version_id BIGINT NOT NULL,
    result_version INT NOT NULL DEFAULT 1,
    total_credits_registered DECIMAL(6,2) NOT NULL,
    total_credits_earned DECIMAL(6,2) NOT NULL,
    sgpa DECIMAL(4,2) NULL,
    cgpa DECIMAL(4,2) NULL,
    percentage DECIMAL(5,2) NULL,
    classification VARCHAR(80) NULL,
    calculation_breakdown_json JSON NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    published_at DATETIME NULL,
    published_by BIGINT NULL,
    UNIQUE KEY uk_res_ver (student_id, semester_id, result_version),
    CONSTRAINT fk_res_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_res_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_res_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sgpa_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    scheme_version_id BIGINT NOT NULL,
    sgpa DECIMAL(4,2) NOT NULL,
    credit_points_sum DECIMAL(8,2) NOT NULL,
    applicable_credits_sum DECIMAL(6,2) NOT NULL,
    calculated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sgpa_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_sgpa_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_sgpa_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cgpa_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    up_to_semester_id BIGINT NOT NULL,
    scheme_version_id BIGINT NOT NULL,
    cgpa DECIMAL(4,2) NOT NULL,
    percentage DECIMAL(5,2) NULL,
    progression_status ENUM('ELIGIBLE','NOT_ELIGIBLE','PENDING_VERIFICATION') NOT NULL DEFAULT 'PENDING_VERIFICATION',
    progression_explanation TEXT NULL,
    calculated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cgpa_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_cgpa_sem FOREIGN KEY (up_to_semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_cgpa_sv FOREIGN KEY (scheme_version_id) REFERENCES scheme_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 8. EXAMINATION CENTRE & BACKLOGS
-- -----------------------------------------------------------------------------
CREATE TABLE examination_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    exam_type ENUM('INTERNAL','VTU_REGULAR','VTU_SUPPLEMENTARY','ODE') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status ENUM('PLANNED','REGISTRATION_OPEN','ONGOING','EVALUATION','PUBLISHED','CLOSED') NOT NULL DEFAULT 'PLANNED',
    CONSTRAINT fk_es_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_es_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE exam_centres (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    centre_code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    UNIQUE KEY uk_ec (college_id, centre_code),
    CONSTRAINT fk_ec_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE exam_rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    exam_centre_id BIGINT NOT NULL,
    classroom_id BIGINT NOT NULL,
    seating_capacity INT NOT NULL,
    CONSTRAINT fk_er_centre FOREIGN KEY (exam_centre_id) REFERENCES exam_centres(id),
    CONSTRAINT fk_er_room FOREIGN KEY (classroom_id) REFERENCES classrooms(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE exam_registrations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    examination_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    registration_type ENUM('REGULAR','BACKLOG','REVALUATION','PHOTOCOPY','CHALLENGE_VALUATION') NOT NULL DEFAULT 'REGULAR',
    fee_paid BOOLEAN NOT NULL DEFAULT FALSE,
    eligible BOOLEAN NOT NULL DEFAULT TRUE,
    status ENUM('APPLIED','APPROVED','REJECTED','HALL_TICKET_ISSUED') NOT NULL DEFAULT 'APPLIED',
    UNIQUE KEY uk_exreg (examination_session_id, student_id, subject_id, registration_type),
    CONSTRAINT fk_exr_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id),
    CONSTRAINT fk_exr_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_exr_subj FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE seating_allocations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    examination_session_id BIGINT NOT NULL,
    exam_room_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    seat_number VARCHAR(32) NOT NULL,
    exam_date DATE NOT NULL,
    session_slot ENUM('MORNING','AFTERNOON') NOT NULL,
    CONSTRAINT fk_seat_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id),
    CONSTRAINT fk_seat_room FOREIGN KEY (exam_room_id) REFERENCES exam_rooms(id),
    CONSTRAINT fk_seat_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE invigilators (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    examination_session_id BIGINT NOT NULL,
    exam_room_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    duty_date DATE NOT NULL,
    session_slot ENUM('MORNING','AFTERNOON') NOT NULL,
    CONSTRAINT fk_inv_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id),
    CONSTRAINT fk_inv_room FOREIGN KEY (exam_room_id) REFERENCES exam_rooms(id),
    CONSTRAINT fk_inv_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hall_tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    examination_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    ticket_number VARCHAR(64) NOT NULL UNIQUE,
    document_path VARCHAR(500) NULL,
    issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by BIGINT NULL,
    CONSTRAINT fk_ht_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id),
    CONSTRAINT fk_ht_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE examination_attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    examination_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    exam_date DATE NOT NULL,
    attendance_status ENUM('PRESENT','ABSENT','MALPRACTICE_REPORTED') NOT NULL,
    recorded_by BIGINT NOT NULL,
    CONSTRAINT fk_ea_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id),
    CONSTRAINT fk_ea_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_ea_subj FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE backlog_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    failure_reason ENUM('FAILED_SEE','INSUFFICIENT_CIE','ATTENDANCE_SHORTAGE','ABSENT','OTHER') NOT NULL,
    status_code VARCHAR(16) NOT NULL,
    cleared BOOLEAN NOT NULL DEFAULT FALSE,
    cleared_in_session_id BIGINT NULL,
    attempts_count INT NOT NULL DEFAULT 1,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bl_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_bl_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_bl_sem FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reexam_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    backlog_record_id BIGINT NOT NULL,
    examination_session_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    new_grade_id BIGINT NULL,
    status ENUM('REGISTERED','APPEARED','CLEARED','NOT_CLEARED') NOT NULL,
    CONSTRAINT fk_re_bl FOREIGN KEY (backlog_record_id) REFERENCES backlog_records(id),
    CONSTRAINT fk_re_sess FOREIGN KEY (examination_session_id) REFERENCES examination_sessions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 9. COMMUNICATION, ANNOUNCEMENTS & REPORT CARDS
-- -----------------------------------------------------------------------------
CREATE TABLE announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    description TEXT NULL,
    category ENUM('GENERAL','ACADEMIC','EXAMINATION','ATTENDANCE','HOLIDAY','EMERGENCY','HOSTEL','PLACEMENT','SPORTS','EVENTS','FEES','IMPORTANT_NOTICE') NOT NULL,
    priority ENUM('LOW','NORMAL','HIGH','URGENT') NOT NULL DEFAULT 'NORMAL',
    status ENUM('DRAFT','PENDING_APPROVAL','SCHEDULED','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledgement_required BOOLEAN NOT NULL DEFAULT FALSE,
    publish_at DATETIME NULL,
    expires_at DATETIME NULL,
    author_user_id BIGINT NOT NULL,
    approved_by BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ann_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_ann_author FOREIGN KEY (author_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE announcement_targets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    announcement_id BIGINT NOT NULL,
    audience_type VARCHAR(64) NOT NULL,
    department_id BIGINT NULL,
    academic_year_id BIGINT NULL,
    semester_number INT NULL,
    section_id BIGINT NULL,
    target_user_id BIGINT NULL,
    include_parents BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_at_ann FOREIGN KEY (announcement_id) REFERENCES announcements(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE announcement_recipients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    announcement_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    read_at DATETIME NULL,
    acknowledged_at DATETIME NULL,
    UNIQUE KEY uk_ar (announcement_id, user_id),
    CONSTRAINT fk_arec_ann FOREIGN KEY (announcement_id) REFERENCES announcements(id),
    CONSTRAINT fk_arec_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE announcement_revisions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    announcement_id BIGINT NOT NULL,
    revision_number INT NOT NULL,
    previous_title VARCHAR(255) NULL,
    previous_message TEXT NULL,
    edited_by BIGINT NOT NULL,
    edited_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_arev_ann FOREIGN KEY (announcement_id) REFERENCES announcements(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    channel ENUM('IN_APP','EMAIL','SMS','WHATSAPP','PUSH') NOT NULL,
    reference_type VARCHAR(64) NULL,
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notif_user (recipient_user_id, is_read),
    CONSTRAINT fk_notif_user FOREIGN KEY (recipient_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notification_delivery_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notification_id BIGINT NOT NULL,
    channel VARCHAR(32) NOT NULL,
    provider_name VARCHAR(64) NULL,
    provider_message_id VARCHAR(180) NULL,
    delivery_status ENUM('QUEUED','SENT','DELIVERED','FAILED','NOT_CONFIGURED') NOT NULL,
    error_message VARCHAR(500) NULL,
    attempted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ndl_notif FOREIGN KEY (notification_id) REFERENCES notifications(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE parent_communications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    guardian_id BIGINT NOT NULL,
    sender_user_id BIGINT NOT NULL,
    channel ENUM('IN_APP','WHATSAPP_API','WHATSAPP_DEEP_LINK','EMAIL') NOT NULL,
    subject VARCHAR(255) NOT NULL,
    message_preview TEXT NOT NULL,
    delivery_status VARCHAR(40) NOT NULL,
    sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pc_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_pc_grd FOREIGN KEY (guardian_id) REFERENCES guardians(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE report_cards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    report_type ENUM('IA_1','IA_2','SEMESTER_EXAM','ATTENDANCE','ACADEMIC_PROGRESS','CONSOLIDATED','BACKLOG','PARENT_PROGRESS') NOT NULL,
    current_version INT NOT NULL DEFAULT 1,
    generated_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rc_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_rc_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_rc_sem FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE report_card_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_card_id BIGINT NOT NULL,
    version_number INT NOT NULL,
    snapshot_payload_json JSON NOT NULL,
    result_id BIGINT NULL,
    generated_by BIGINT NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_rcv (report_card_id, version_number),
    CONSTRAINT fk_rcv_rc FOREIGN KEY (report_card_id) REFERENCES report_cards(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE report_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_card_version_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rd_rcv FOREIGN KEY (report_card_version_id) REFERENCES report_card_versions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE document_access_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_document_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    intended_user_id BIGINT NULL,
    expires_at DATETIME NOT NULL,
    max_downloads INT NOT NULL DEFAULT 5,
    download_count INT NOT NULL DEFAULT 0,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dat_doc FOREIGN KEY (report_document_id) REFERENCES report_documents(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 10. FINANCE & ACCOUNTS
-- -----------------------------------------------------------------------------
CREATE TABLE fee_structures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    programme_id BIGINT NULL,
    academic_year_id BIGINT NOT NULL,
    fee_category ENUM('TUITION','ADMISSION','EXAMINATION','HOSTEL','MESS','TRANSPORT','LAB','LIBRARY_FINE','OTHER') NOT NULL,
    quota VARCHAR(40) NULL,
    amount DECIMAL(12,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_fs_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_fs_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(64) NOT NULL UNIQUE,
    student_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    due_date DATE NULL,
    status ENUM('PENDING','PARTIALLY_PAID','PAID','CANCELLED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_inv_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_inv_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_reference VARCHAR(100) NOT NULL UNIQUE,
    invoice_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    payment_method ENUM('CASH','UPI','CARD','NET_BANKING','DD','CHALLAN','ONLINE_GATEWAY') NOT NULL,
    payment_status ENUM('COMPLETED','FAILED','REVERSED') NOT NULL DEFAULT 'COMPLETED',
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    operator_user_id BIGINT NOT NULL,
    remarks VARCHAR(500) NULL,
    CONSTRAINT fk_pay_inv FOREIGN KEY (invoice_id) REFERENCES invoices(id),
    CONSTRAINT fk_pay_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL UNIQUE,
    receipt_number VARCHAR(64) NOT NULL UNIQUE,
    document_path VARCHAR(500) NULL,
    issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rec_pay FOREIGN KEY (payment_id) REFERENCES payments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE scholarships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    scheme_name VARCHAR(200) NOT NULL,
    sanctioned_amount DECIMAL(12,2) NOT NULL,
    status ENUM('APPLIED','VERIFIED','SANCTIONED','DISBURSED','REJECTED') NOT NULL DEFAULT 'APPLIED',
    CONSTRAINT fk_sch_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_sch_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status ENUM('REQUESTED','APPROVED','PROCESSED','REJECTED') NOT NULL DEFAULT 'REQUESTED',
    approved_by BIGINT NULL,
    processed_at DATETIME NULL,
    CONSTRAINT fk_ref_pay FOREIGN KEY (payment_id) REFERENCES payments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 11. HOSTEL, LIBRARY & CAMPUS SERVICES
-- -----------------------------------------------------------------------------
CREATE TABLE hostels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(180) NOT NULL,
    hostel_type ENUM('BOYS','GIRLS') NOT NULL,
    warden_employee_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_hostel_code (college_id, code),
    CONSTRAINT fk_hos_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_blocks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    block_name VARCHAR(100) NOT NULL,
    floors_count INT NOT NULL DEFAULT 1,
    CONSTRAINT fk_hb_hos FOREIGN KEY (hostel_id) REFERENCES hostels(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_block_id BIGINT NOT NULL,
    floor_number INT NOT NULL,
    room_number VARCHAR(32) NOT NULL,
    sharing_type ENUM('SINGLE','TWO_SHARING','THREE_SHARING','DORMITORY') NOT NULL,
    bathroom_type ENUM('ATTACHED','COMMON') NOT NULL,
    capacity INT NOT NULL,
    facilities_json JSON NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_hr (hostel_block_id, room_number),
    CONSTRAINT fk_hr_hb FOREIGN KEY (hostel_block_id) REFERENCES hostel_blocks(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_beds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_room_id BIGINT NOT NULL,
    bed_code VARCHAR(16) NOT NULL,
    occupied BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE KEY uk_bed (hostel_room_id, bed_code),
    CONSTRAINT fk_bed_hr FOREIGN KEY (hostel_room_id) REFERENCES hostel_rooms(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_allocations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    hostel_bed_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    allocated_by BIGINT NOT NULL,
    CONSTRAINT fk_ha_stu FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_ha_bed FOREIGN KEY (hostel_bed_id) REFERENCES hostel_beds(id),
    CONSTRAINT fk_ha_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_fees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    sharing_type VARCHAR(32) NOT NULL,
    academic_year_id BIGINT NOT NULL,
    annual_fee DECIMAL(12,2) NOT NULL,
    caution_deposit DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_hf_hos FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_hf_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE mess_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    record_date DATE NOT NULL,
    meal_type ENUM('BREAKFAST','LUNCH','SNACKS','DINNER') NOT NULL,
    present BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_mr_hos FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_mr_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE visitor_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    visitor_name VARCHAR(200) NOT NULL,
    relationship VARCHAR(80) NOT NULL,
    phone VARCHAR(30) NULL,
    visit_in DATETIME NOT NULL,
    visit_out DATETIME NULL,
    approved_by BIGINT NULL,
    CONSTRAINT fk_vr_hos FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_vr_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE hostel_complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hostel_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    category VARCHAR(80) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('SUBMITTED','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL DEFAULT 'SUBMITTED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hc_hos FOREIGN KEY (hostel_id) REFERENCES hostels(id),
    CONSTRAINT fk_hc_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE books (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    isbn VARCHAR(32) NULL,
    title VARCHAR(300) NOT NULL,
    author VARCHAR(255) NOT NULL,
    publisher VARCHAR(200) NULL,
    edition VARCHAR(64) NULL,
    department_id BIGINT NULL,
    subject_category VARCHAR(120) NULL,
    is_digital BOOLEAN NOT NULL DEFAULT FALSE,
    digital_resource_url VARCHAR(500) NULL,
    CONSTRAINT fk_bk_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE book_copies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id BIGINT NOT NULL,
    accession_number VARCHAR(64) NOT NULL UNIQUE,
    status ENUM('AVAILABLE','ISSUED','RESERVED','DAMAGED','LOST') NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_bc_book FOREIGN KEY (book_id) REFERENCES books(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE book_issues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_copy_id BIGINT NOT NULL,
    borrower_user_id BIGINT NOT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status ENUM('ISSUED','RETURNED','OVERDUE') NOT NULL DEFAULT 'ISSUED',
    issued_by BIGINT NOT NULL,
    CONSTRAINT fk_bi_copy FOREIGN KEY (book_copy_id) REFERENCES book_copies(id),
    CONSTRAINT fk_bi_user FOREIGN KEY (borrower_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE book_returns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_issue_id BIGINT NOT NULL UNIQUE,
    return_date DATE NOT NULL,
    received_by BIGINT NOT NULL,
    condition_notes VARCHAR(255) NULL,
    CONSTRAINT fk_br_issue FOREIGN KEY (book_issue_id) REFERENCES book_issues(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    reserved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('ACTIVE','FULFILLED','CANCELLED','EXPIRED') NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT fk_resv_book FOREIGN KEY (book_id) REFERENCES books(id),
    CONSTRAINT fk_resv_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE library_fines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_issue_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    status ENUM('UNPAID','PAID','WAIVED') NOT NULL DEFAULT 'UNPAID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lf_issue FOREIGN KEY (book_issue_id) REFERENCES book_issues(id),
    CONSTRAINT fk_lf_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 12. LABORATORIES, SPORTS, PLACEMENTS, PROJECTS & GRIEVANCES
-- -----------------------------------------------------------------------------
CREATE TABLE laboratory_equipment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    laboratory_id BIGINT NOT NULL,
    equipment_code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    purchase_date DATE NULL,
    condition_status ENUM('GOOD','NEEDS_CALIBRATION','UNDER_REPAIR','DAMAGED','RETIRED') NOT NULL DEFAULT 'GOOD',
    CONSTRAINT fk_le_lab FOREIGN KEY (laboratory_id) REFERENCES laboratories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE equipment_maintenance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    equipment_id BIGINT NOT NULL,
    maintenance_type ENUM('CALIBRATION','REPAIR','ROUTINE') NOT NULL,
    performed_date DATE NOT NULL,
    notes VARCHAR(500) NULL,
    performed_by VARCHAR(150) NULL,
    CONSTRAINT fk_em_eq FOREIGN KEY (equipment_id) REFERENCES laboratory_equipment(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sports_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    category ENUM('INDOOR','OUTDOOR','INTER_COLLEGE','NSS','CULTURAL') NOT NULL,
    event_date DATE NOT NULL,
    coordinator_employee_id BIGINT NULL,
    CONSTRAINT fk_se_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sports_teams (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sports_event_id BIGINT NOT NULL,
    team_name VARCHAR(150) NOT NULL,
    captain_student_id BIGINT NULL,
    achievement VARCHAR(255) NULL,
    CONSTRAINT fk_st_event FOREIGN KEY (sports_event_id) REFERENCES sports_events(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    industry VARCHAR(120) NULL,
    website VARCHAR(255) NULL,
    hr_contact_email VARCHAR(180) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE placements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    drive_title VARCHAR(200) NOT NULL,
    drive_date DATE NULL,
    min_cgpa DECIMAL(4,2) NULL,
    max_active_backlogs INT NULL,
    package_lpa DECIMAL(6,2) NULL,
    CONSTRAINT fk_pl_comp FOREIGN KEY (company_id) REFERENCES companies(id),
    CONSTRAINT fk_pl_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    project_type ENUM('MINI_PROJECT','MAJOR_PROJECT','FINAL_YEAR','COMMUNITY_PROJECT','RESEARCH') NOT NULL,
    title VARCHAR(300) NOT NULL,
    problem_statement TEXT NULL,
    guide_employee_id BIGINT NOT NULL,
    co_guide_employee_id BIGINT NULL,
    status ENUM('PROPOSED','APPROVED','IN_PROGRESS','DEMONSTRATED','COMPLETED') NOT NULL DEFAULT 'PROPOSED',
    CONSTRAINT fk_prj_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_prj_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_prj_guide FOREIGN KEY (guide_employee_id) REFERENCES employees(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE project_members (
    project_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (project_id, student_id),
    CONSTRAINT fk_pm_prj FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_pm_stu FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE project_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    review_stage VARCHAR(100) NOT NULL,
    review_date DATE NOT NULL,
    marks DECIMAL(6,2) NULL,
    feedback TEXT NULL,
    reviewer_employee_id BIGINT NOT NULL,
    CONSTRAINT fk_prev_prj FOREIGN KEY (project_id) REFERENCES projects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE service_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_number VARCHAR(64) NOT NULL UNIQUE,
    requester_user_id BIGINT NOT NULL,
    target_office_id BIGINT NULL,
    target_department_id BIGINT NULL,
    category VARCHAR(80) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    is_sensitive BOOLEAN NOT NULL DEFAULT FALSE,
    status ENUM('SUBMITTED','ASSIGNED','UNDER_REVIEW','ACTION_TAKEN','RESOLVED','CLOSED') NOT NULL DEFAULT 'SUBMITTED',
    assigned_to_user_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sr_req FOREIGN KEY (requester_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grievances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL UNIQUE,
    grievance_type ENUM('ACADEMIC','EXAMINATION','HOSTEL','ANTI_RAGGING','HARASSMENT','GENERAL') NOT NULL,
    restricted_access BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_grv_sr FOREIGN KEY (service_request_id) REFERENCES service_requests(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 13. IMMUTABLE AUDIT LOGS, WORKFLOWS & SYSTEM EVENTS
-- -----------------------------------------------------------------------------
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    actor_username VARCHAR(100) NULL,
    action_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NULL,
    previous_value_json JSON NULL,
    new_value_json JSON NULL,
    reason VARCHAR(500) NULL,
    approval_status VARCHAR(40) NULL,
    approving_authority_user_id BIGINT NULL,
    ip_address VARCHAR(64) NULL,
    session_id VARCHAR(120) NULL,
    occurred_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_actor (actor_user_id, occurred_at),
    INDEX idx_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE record_revisions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT NOT NULL,
    revision_number INT NOT NULL,
    snapshot_json JSON NOT NULL,
    changed_by BIGINT NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rr_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE approval_workflows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_type VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT NOT NULL,
    requested_by BIGINT NOT NULL,
    current_status ENUM('PENDING','APPROVED','REJECTED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE approval_actions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    decision ENUM('APPROVED','REJECTED','RETURNED') NOT NULL,
    remarks VARCHAR(500) NULL,
    acted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_aa_wf FOREIGN KEY (workflow_id) REFERENCES approval_workflows(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE system_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(80) NOT NULL,
    severity ENUM('INFO','WARN','ERROR','CRITICAL') NOT NULL DEFAULT 'INFO',
    message VARCHAR(1000) NOT NULL,
    details_json JSON NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
