-- =============================================================================
-- KVG CAMPUS 360 - Timetable Slots & Academic Calendar Events
-- Flyway Migration V4
-- =============================================================================

CREATE TABLE timetable_slots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    faculty_employee_id BIGINT NOT NULL,
    classroom_id BIGINT NULL,
    laboratory_id BIGINT NULL,
    day_of_week ENUM('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY') NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_type ENUM('THEORY','LAB','TUTORIAL','SEMINAR','SPECIAL_CLASS') NOT NULL DEFAULT 'THEORY',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_tt_faculty (academic_year_id, day_of_week, faculty_employee_id, active),
    INDEX idx_tt_section (academic_year_id, day_of_week, section_id, active),
    CONSTRAINT fk_tt_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_tt_sem FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_tt_sec FOREIGN KEY (section_id) REFERENCES sections(id),
    CONSTRAINT fk_tt_subj FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_tt_emp FOREIGN KEY (faculty_employee_id) REFERENCES employees(id),
    CONSTRAINT fk_tt_room FOREIGN KEY (classroom_id) REFERENCES classrooms(id),
    CONSTRAINT fk_tt_lab FOREIGN KEY (laboratory_id) REFERENCES laboratories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE academic_calendar_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    college_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    event_date DATE NOT NULL,
    title VARCHAR(200) NOT NULL,
    event_type ENUM('HOLIDAY','WORKING_DAY','EXAM','EVENT','SPECIAL_CLASS') NOT NULL,
    description VARCHAR(500) NULL,
    created_by BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ace_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_ace_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
