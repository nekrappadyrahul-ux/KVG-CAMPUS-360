package edu.kvgce.campus360.backend.vtuengine;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class VtuEngineIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdSvIds = new ArrayList<>();
    private final List<Long> createdSubjectIds = new ArrayList<>();
    private final List<Long> createdCourseIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long sid : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM backlog_records WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM cgpa_records WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM sgpa_records WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM results WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM grades WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", sid);
        }
        for (Long svId : createdSvIds) {
            jdbcTemplate.update("DELETE FROM grade_scales WHERE scheme_version_id = ?", svId);
            jdbcTemplate.update("DELETE FROM subject_credits WHERE scheme_version_id = ?", svId);
            jdbcTemplate.update("DELETE FROM scheme_versions WHERE id = ?", svId);
        }
        for (Long id : createdSubjectIds) jdbcTemplate.update("DELETE FROM subjects WHERE id = ?", id);
        for (Long id : createdCourseIds) jdbcTemplate.update("DELETE FROM courses WHERE id = ?", id);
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
    void shouldCalculateSgpaCgpaPercentageAndClearBacklogsAcrossAttempts() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022' LIMIT 1", Long.class);

        String examToken = loginWithUser("exam_" + tag, "EXAM_CONTROLLER", null, collegeId);

        // Create and verify scheme version
        MvcResult svRes = mockMvc.perform(post("/api/v1/schemes/versions")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("schemeId", schemeId),
                                Map.entry("versionCode", "2022-E" + tag),
                                Map.entry("effectiveDate", "2022-09-01"),
                                Map.entry("minCiePercent", 40.0),
                                Map.entry("minSeePercent", 35.0),
                                Map.entry("minTotalPercent", 40.0),
                                Map.entry("percentageFormulaType", "CGPA_TIMES_10"),
                                Map.entry("includeFailedInSgpaDenominator", true),
                                Map.entry("firstYearMaxFailedCredits", 16)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long svId = objectMapper.readTree(svRes.getResponse().getContentAsString()).get("id").asLong();
        createdSvIds.add(svId);

        mockMvc.perform(post("/api/v1/schemes/versions/" + svId + "/verify")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("officialSourceReference", "VTU-REG-" + tag))))
                .andExpect(status().isOk());

        addScale(examToken, svId, "O", 90, 100, 10, true);
        addScale(examToken, svId, "A+", 80, 89.99, 9, true);
        addScale(examToken, svId, "A", 70, 79.99, 8, true);
        addScale(examToken, svId, "F", 0, 39.99, 0, false);

        // Dept, Prog, AY, Sem, Sec, Course, Subjects, Student
        jdbcTemplate.update("INSERT INTO departments (college_id, code, name) VALUES (?, ?, ?)",
                collegeId, "VE" + tag, "VTU Engine Dept " + tag);
        Long deptId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdDeptIds.add(deptId);

        jdbcTemplate.update("INSERT INTO programmes (college_id, department_id, code, name, level, duration_years, total_semesters) VALUES (?, ?, ?, ?, 'UG', 4, 8)",
                collegeId, deptId, "PV" + tag, "B.E. " + tag);
        Long progId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdProgIds.add(progId);

        jdbcTemplate.update("INSERT INTO academic_years (college_id, year_label, start_date, end_date, is_current) VALUES (?, ?, ?, ?, FALSE)",
                collegeId, "AYV-" + tag, LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30));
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
                schemeId, deptId, "CV-" + tag, "Core Course " + tag);
        Long courseId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdCourseIds.add(courseId);

        Long sub1 = insertSubject(courseId, progId, "S1-" + tag, "Algorithms", false);
        Long sub2 = insertSubject(courseId, progId, "S2-" + tag, "Operating Systems", false);
        Long sub3 = insertSubject(courseId, progId, "S3-" + tag, "NSS Mandatory", true);

        setCredits(examToken, sub1, svId, 4.0);
        setCredits(examToken, sub2, svId, 3.0);

        User stuUser = createUser("vstu_" + tag, "vstu_" + tag + "@kvgce.edu.in", "STUDENT", null, collegeId);
        jdbcTemplate.update("""
                INSERT INTO students (user_id, college_id, department_id, programme_id, scheme_id, admission_number, usn, full_name,
                  admission_year, current_semester, current_section_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 2024, 3, ?)
                """, stuUser.getId(), collegeId, deptId, progId, schemeId,
                "ADMV-" + tag, "4KV24VT" + tag, "VTU Student " + tag, secId);
        Long studentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdStudentIds.add(studentId);
        String stuToken = login("vstu_" + tag);

        // Attempt 1: S1 = 93 (O, 10), S2 = 30+15 (45 total, SEE=15/50=30% < 35% -> F!), S3 = zero-credit PASS
        recordGrade(examToken, studentId, semId, sub1, svId, 45, 48);
        recordGrade(examToken, studentId, semId, sub2, svId, 30, 15);
        recordGrade(examToken, studentId, semId, sub3, svId, 40, 40);

        // SGPA v1 = (4*10 + 3*0)/7 = 5.71
        mockMvc.perform(post("/api/v1/vtu/students/" + studentId + "/semesters/" + semId + "/sgpa?schemeVersionId=" + svId)
                        .header("Authorization", "Bearer " + examToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultVersion").value(1))
                .andExpect(jsonPath("$.sgpa").value(5.71))
                .andExpect(jsonPath("$.creditsEarned").value(4.0));

        // Student can view own backlog (S2, FAILED_SEE, cleared=false)
        mockMvc.perform(get("/api/v1/vtu/students/" + studentId + "/backlogs")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].failureReason").value("FAILED_SEE"))
                .andExpect(jsonPath("$[0].cleared").value(false));

        // Attempt 2 for S2: CIE 30 + SEE 45 = 75 -> A (8) -> clears backlog!
        recordGrade(examToken, studentId, semId, sub2, svId, 30, 45);

        mockMvc.perform(get("/api/v1/vtu/students/" + studentId + "/backlogs")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cleared").value(true))
                .andExpect(jsonPath("$[0].attemptsCount").value(2));

        // SGPA v2 = (4*10 + 3*8)/7 = 9.14
        mockMvc.perform(post("/api/v1/vtu/students/" + studentId + "/semesters/" + semId + "/sgpa?schemeVersionId=" + svId + "&publish=true")
                        .header("Authorization", "Bearer " + examToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultVersion").value(2))
                .andExpect(jsonPath("$.sgpa").value(9.14))
                .andExpect(jsonPath("$.creditsEarned").value(7.0));

        // CGPA & Progression
        mockMvc.perform(post("/api/v1/vtu/students/" + studentId + "/semesters/" + semId + "/cgpa-progression?schemeVersionId=" + svId)
                        .header("Authorization", "Bearer " + examToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(9.14))
                .andExpect(jsonPath("$.percentage").value(91.4))
                .andExpect(jsonPath("$.degreeClassification").value("First Class with Distinction"))
                .andExpect(jsonPath("$.progressionStatus").value("ELIGIBLE"))
                .andExpect(jsonPath("$.activeBacklogCount").value(0));
    }

    private void addScale(String token, Long svId, String letter, double min, double max, double gp, boolean pass) throws Exception {
        mockMvc.perform(post("/api/v1/schemes/grade-scales")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "schemeVersionId", svId, "gradeLetter", letter,
                                "minPercent", min, "maxPercent", max, "gradePoint", gp, "pass", pass))))
                .andExpect(status().isOk());
    }

    private void setCredits(String token, Long subjId, Long svId, double credits) throws Exception {
        mockMvc.perform(post("/api/v1/schemes/credits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectId", subjId, "schemeVersionId", svId, "credits", credits,
                                "lectureHours", 3, "tutorialHours", 0, "practicalHours", 0))))
                .andExpect(status().isOk());
    }

    private void recordGrade(String token, Long studentId, Long semId, Long subjId, Long svId, double cie, double see) throws Exception {
        mockMvc.perform(post("/api/v1/vtu/grades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", studentId, "semesterId", semId, "subjectId", subjId,
                                "schemeVersionId", svId, "cieMarks", cie, "seeMarks", see, "publishNow", true))))
                .andExpect(status().isCreated());
    }

    private Long insertSubject(Long courseId, Long progId, String code, String name, boolean zeroCredit) {
        jdbcTemplate.update("INSERT INTO subjects (course_id, programme_id, semester_number, subject_code, subject_name, is_zero_credit) VALUES (?, ?, 3, ?, ?, ?)",
                courseId, progId, code, name, zeroCredit);
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSubjectIds.add(id);
        return id;
    }

    private User createUser(String username, String email, String roleCode, Long deptId, Long collegeId) {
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
        createUser(username, username + "@kvgce.edu.in", roleCode, deptId, collegeId);
        return login(username);
    }

    private String login(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", "TestPass@123!", "clientType", "API_CLIENT"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
