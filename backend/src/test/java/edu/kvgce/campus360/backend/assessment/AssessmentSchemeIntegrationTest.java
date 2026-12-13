package edu.kvgce.campus360.backend.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AssessmentSchemeIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdAssessmentIds = new ArrayList<>();
    private final List<Long> createdSchemeVersionIds = new ArrayList<>();
    private final List<Long> createdAllocIds = new ArrayList<>();
    private final List<Long> createdSubjectIds = new ArrayList<>();
    private final List<Long> createdCourseIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdEmployeeIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long aid : createdAssessmentIds) {
            jdbcTemplate.update("DELETE FROM marks_history WHERE mark_id IN (SELECT id FROM marks WHERE assessment_id = ?)", aid);
            jdbcTemplate.update("DELETE FROM marks WHERE assessment_id = ?", aid);
            jdbcTemplate.update("DELETE FROM assessment_components WHERE assessment_id = ?", aid);
            jdbcTemplate.update("DELETE FROM assessments WHERE id = ?", aid);
        }
        for (Long svId : createdSchemeVersionIds) {
            jdbcTemplate.update("DELETE FROM grade_scales WHERE scheme_version_id = ?", svId);
            jdbcTemplate.update("DELETE FROM subject_credits WHERE scheme_version_id = ?", svId);
            jdbcTemplate.update("DELETE FROM regulations WHERE scheme_version_id = ?", svId);
            jdbcTemplate.update("DELETE FROM scheme_versions WHERE id = ?", svId);
        }
        for (Long id : createdAllocIds) jdbcTemplate.update("DELETE FROM subject_allocations WHERE id = ?", id);
        for (Long id : createdSubjectIds) jdbcTemplate.update("DELETE FROM subjects WHERE id = ?", id);
        for (Long id : createdCourseIds) jdbcTemplate.update("DELETE FROM courses WHERE id = ?", id);
        for (Long id : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", id);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", id);
        }
        for (Long id : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM department_assignments WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM employment_records WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM staff_profiles WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM employees WHERE id = ?", id);
        }
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", id);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
        for (Long id : createdSectionIds) jdbcTemplate.update("DELETE FROM sections WHERE id = ?", id);
        for (Long id : createdSemesterIds) jdbcTemplate.update("DELETE FROM semesters WHERE id = ?", id);
        for (Long id : createdAyIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", id);
        for (Long id : createdProgIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", id);
        for (Long id : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", id);
    }

    @Test
    void shouldEnforceSchemeVerificationFacultyAllocationAndMarksLocking() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022' LIMIT 1", Long.class);

        String adminToken = loginWithUser("reg_" + tag, "REGISTRAR", null, collegeId);

        // 1. Create Scheme Version (must default to AWAITING_VERIFICATION)
        MvcResult svRes = mockMvc.perform(post("/api/v1/schemes/versions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "schemeId", schemeId,
                                "versionCode", "2022-V" + tag,
                                "effectiveDate", "2022-09-01",
                                "cieMaxMarks", 50,
                                "seeMaxMarks", 50,
                                "percentageFormulaType", "CGPA_TIMES_10"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificationStatus").value("AWAITING_VERIFICATION"))
                .andReturn();
        Long svId = objectMapper.readTree(svRes.getResponse().getContentAsString()).get("id").asLong();
        createdSchemeVersionIds.add(svId);

        // Verify with circular reference
        mockMvc.perform(post("/api/v1/schemes/versions/" + svId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "officialSourceReference", "VTU/ACA/2022-23/TEST-" + tag
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"));

        // Add grade scale entry
        mockMvc.perform(post("/api/v1/schemes/grade-scales")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "schemeVersionId", svId,
                                "gradeLetter", "O",
                                "minPercent", 90,
                                "maxPercent", 100,
                                "gradePoint", 10,
                                "pass", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeLetter").value("O"));

        // Setup department, programme, academic year, semester, section, course, subject, student
        jdbcTemplate.update("INSERT INTO departments (college_id, code, name) VALUES (?, ?, ?)",
                collegeId, "AS" + tag, "Assessment Dept " + tag);
        Long deptId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdDeptIds.add(deptId);

        jdbcTemplate.update("INSERT INTO programmes (college_id, department_id, code, name, level, duration_years, total_semesters) VALUES (?, ?, ?, ?, 'UG', 4, 8)",
                collegeId, deptId, "PR" + tag, "B.E. " + tag);
        Long progId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdProgIds.add(progId);

        jdbcTemplate.update("INSERT INTO academic_years (college_id, year_label, start_date, end_date, is_current) VALUES (?, ?, ?, ?, FALSE)",
                collegeId, "AY-" + tag, LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30));
        Long ayId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdAyIds.add(ayId);

        jdbcTemplate.update("INSERT INTO semesters (academic_year_id, programme_id, semester_number, term_type) VALUES (?, ?, 3, 'ODD')",
                ayId, progId);
        Long semId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSemesterIds.add(semId);

        jdbcTemplate.update("INSERT INTO sections (department_id, programme_id, academic_year_id, semester_number, section_code) VALUES (?, ?, ?, 3, 'A')",
                deptId, progId, ayId);
        Long secId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSectionIds.add(secId);

        jdbcTemplate.update("INSERT INTO courses (scheme_id, department_id, course_code, title, course_type) VALUES (?, ?, ?, ?, 'THEORY')",
                schemeId, deptId, "BCS301-" + tag, "Data Structures " + tag);
        Long courseId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdCourseIds.add(courseId);

        jdbcTemplate.update("INSERT INTO subjects (course_id, programme_id, semester_number, subject_code, subject_name) VALUES (?, ?, 3, ?, ?)",
                courseId, progId, "BCS301-" + tag, "Data Structures");
        Long subjId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSubjectIds.add(subjId);

        // Set subject credits for svId
        mockMvc.perform(post("/api/v1/schemes/credits")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectId", subjId,
                                "schemeVersionId", svId,
                                "credits", 4.0,
                                "lectureHours", 3,
                                "tutorialHours", 0,
                                "practicalHours", 2
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credits").value(4.0));

        // Create student
        String stuUsername = "stu_" + tag;
        String stuEmail = stuUsername + "@kvgce.edu.in";
        User stuUser = createUser(stuUsername, stuEmail, "Student " + tag, "STUDENT", null, collegeId);
        jdbcTemplate.update("""
                INSERT INTO students (user_id, college_id, department_id, programme_id, scheme_id, admission_number, usn, full_name,
                  admission_year, current_semester, current_section_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 2024, 3, ?)
                """, stuUser.getId(), collegeId, deptId, progId, schemeId,
                "ADM-" + tag, "4KV24CS" + tag, "Student " + tag, secId);
        Long studentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdStudentIds.add(studentId);

        // Create allocated faculty, unassigned faculty, and HOD
        String allocToken = loginWithUser("fac1_" + tag, "FACULTY", deptId, collegeId);
        Long allocUserId = createdUserIds.get(createdUserIds.size() - 1);
        Long allocEmpId = createEmployee(allocUserId, collegeId, deptId, "EMP-A-" + tag);

        String otherToken = loginWithUser("fac2_" + tag, "FACULTY", deptId, collegeId);
        String hodToken = loginWithUser("hod_" + tag, "HOD", deptId, collegeId);

        jdbcTemplate.update("""
                INSERT INTO subject_allocations (subject_id, section_id, employee_id, academic_year_id, allocation_role, active)
                VALUES (?, ?, ?, ?, 'PRIMARY_FACULTY', TRUE)
                """, subjId, secId, allocEmpId, ayId);
        createdAllocIds.add(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));

        // 2. Allocated faculty creates IA_1 assessment
        MvcResult asmRes = mockMvc.perform(post("/api/v1/assessments")
                        .header("Authorization", "Bearer " + allocToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYearId", ayId,
                                "semesterId", semId,
                                "sectionId", secId,
                                "subjectId", subjId,
                                "assessmentType", "IA_1",
                                "title", "Internal Assessment 1",
                                "maxMarks", 25.00
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long asmId = objectMapper.readTree(asmRes.getResponse().getContentAsString()).get("id").asLong();
        createdAssessmentIds.add(asmId);

        // 3. Unassigned faculty cannot record marks -> 403
        mockMvc.perform(post("/api/v1/assessments/" + asmId + "/marks")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(Map.of(
                                "studentId", studentId,
                                "obtainedMarks", 20.0,
                                "absent", false
                        )))))
                .andExpect(status().isForbidden());

        // 4. Allocated faculty records marks -> 200
        MvcResult markRes = mockMvc.perform(post("/api/v1/assessments/" + asmId + "/marks")
                        .header("Authorization", "Bearer " + allocToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(Map.of(
                                "studentId", studentId,
                                "obtainedMarks", 22.5,
                                "absent", false,
                                "remarks", "Initial IA1 entry"
                        )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].obtainedMarks").value(22.5))
                .andReturn();
        Long markId = objectMapper.readTree(markRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        // 5. HOD locks assessment -> faculty cannot silently overwrite (409)
        mockMvc.perform(post("/api/v1/assessments/" + asmId + "/lock")
                        .header("Authorization", "Bearer " + hodToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lockStatus").value("LOCKED"));

        mockMvc.perform(post("/api/v1/assessments/" + asmId + "/marks")
                        .header("Authorization", "Bearer " + allocToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(Map.of(
                                "studentId", studentId,
                                "obtainedMarks", 24.0,
                                "absent", false
                        )))))
                .andExpect(status().isConflict());

        // 6. HOD reopens with reason -> OPEN, and marks history retains audit trail
        mockMvc.perform(post("/api/v1/assessments/" + asmId + "/reopen")
                        .header("Authorization", "Bearer " + hodToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Recounting approved"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lockStatus").value("OPEN"));

        MvcResult histRes = mockMvc.perform(get("/api/v1/assessments/marks/" + markId + "/history")
                        .header("Authorization", "Bearer " + hodToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode hist = objectMapper.readTree(histRes.getResponse().getContentAsString());
        assertThat(hist.size()).isGreaterThanOrEqualTo(3);
    }

    private Long createEmployee(Long userId, Long collegeId, Long deptId, String empCode) {
        jdbcTemplate.update("""
                INSERT INTO employees (user_id, college_id, employee_code, full_name, official_email, staff_category, employment_type, joining_date, employment_status)
                VALUES (?, ?, ?, ?, ?, 'TEACHING', 'PERMANENT', '2024-01-01', 'ACTIVE')
                """, userId, collegeId, empCode, "Faculty " + empCode, empCode.toLowerCase() + "@kvgce.edu.in");
        Long empId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdEmployeeIds.add(empId);
        jdbcTemplate.update("""
                INSERT INTO department_assignments (employee_id, department_id, assignment_role, effective_from, active)
                VALUES (?, ?, 'FACULTY', '2024-01-01', TRUE)
                """, empId, deptId);
        return empId;
    }

    private User createUser(String username, String email, String fullName, String roleCode, Long deptId, Long collegeId) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("TestPass@123!"));
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setMustChangePassword(false);
        User saved = userRepository.save(u);
        createdUserIds.add(saved.getId());

        Role r = roleRepository.findByCode(roleCode).orElseThrow();
        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(r);
        ur.setCollegeId(collegeId);
        ur.setDepartmentId(deptId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);
        return saved;
    }

    private String loginWithUser(String username, String roleCode, Long deptId, Long collegeId) throws Exception {
        createUser(username, username + "@kvgce.edu.in", username, roleCode, deptId, collegeId);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username,
                                "password", "TestPass@123!",
                                "clientType", "API_CLIENT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
