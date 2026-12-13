package edu.kvgce.campus360.backend.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import java.nio.file.Files;
import java.nio.file.Paths;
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
class ReportCardIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdGuardianIds = new ArrayList<>();
    private final List<Long> createdEmployeeIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<String> createdFiles = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (String path : createdFiles) {
            try { Files.deleteIfExists(Paths.get(path)); } catch (Exception ignored) {}
        }
        for (Long sid : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM document_access_tokens WHERE report_document_id IN (SELECT id FROM report_documents WHERE report_card_version_id IN (SELECT id FROM report_card_versions WHERE report_card_id IN (SELECT id FROM report_cards WHERE student_id = ?)))", sid);
            jdbcTemplate.update("DELETE FROM report_documents WHERE report_card_version_id IN (SELECT id FROM report_card_versions WHERE report_card_id IN (SELECT id FROM report_cards WHERE student_id = ?))", sid);
            jdbcTemplate.update("DELETE FROM report_card_versions WHERE report_card_id IN (SELECT id FROM report_cards WHERE student_id = ?)", sid);
            jdbcTemplate.update("DELETE FROM report_cards WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM parent_communications WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM mentor_assignments WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM student_guardians WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", sid);
        }
        for (Long gid : createdGuardianIds) jdbcTemplate.update("DELETE FROM guardians WHERE id = ?", gid);
        for (Long eid : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM department_assignments WHERE employee_id = ?", eid);
            jdbcTemplate.update("DELETE FROM employees WHERE id = ?", eid);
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
    void shouldGenerateVersionedPdfReportCardsAndEnforceTokenAndConsentOnWhatsAppShare() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022' LIMIT 1", Long.class);

        jdbcTemplate.update("INSERT INTO departments (college_id, code, name) VALUES (?, ?, ?)",
                collegeId, "RP" + tag, "Reporting Dept " + tag);
        Long deptId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdDeptIds.add(deptId);

        jdbcTemplate.update("INSERT INTO programmes (college_id, department_id, code, name, level, duration_years, total_semesters) VALUES (?, ?, ?, ?, 'UG', 4, 8)",
                collegeId, deptId, "PR" + tag, "B.E. " + tag);
        Long progId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdProgIds.add(progId);

        jdbcTemplate.update("INSERT INTO academic_years (college_id, year_label, start_date, end_date, is_current) VALUES (?, ?, ?, ?, FALSE)",
                collegeId, "AYR-" + tag, LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30));
        Long ayId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdAyIds.add(ayId);

        jdbcTemplate.update("INSERT INTO semesters (academic_year_id, programme_id, semester_number, term_type) VALUES (?, ?, 4, 'EVEN')",
                ayId, progId);
        Long semId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSemesterIds.add(semId);

        jdbcTemplate.update("INSERT INTO sections (department_id, programme_id, academic_year_id, semester_number, section_code) VALUES (?, ?, ?, 4, 'A')",
                deptId, progId, ayId);
        Long secId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSectionIds.add(secId);

        String mentorToken = loginWithUser("mentor_" + tag, "MENTOR", deptId, collegeId);
        Long mentorUserId = createdUserIds.get(createdUserIds.size() - 1);
        jdbcTemplate.update("""
                INSERT INTO employees (user_id, college_id, employee_code, full_name, official_email, staff_category, employment_type, joining_date, employment_status)
                VALUES (?, ?, ?, ?, ?, 'TEACHING', 'PERMANENT', '2024-01-01', 'ACTIVE')
                """, mentorUserId, collegeId, "EMP-M-" + tag, "Mentor " + tag, "mentor_" + tag + "@kvgce.edu.in");
        Long mentorEmpId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdEmployeeIds.add(mentorEmpId);

        User stuUser = createUser("rstu_" + tag, "rstu_" + tag + "@kvgce.edu.in", "STUDENT", deptId, collegeId);
        jdbcTemplate.update("""
                INSERT INTO students (user_id, college_id, department_id, programme_id, scheme_id, admission_number, usn, full_name,
                  phone, admission_year, current_semester, current_section_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, '919876543210', 2024, 4, ?)
                """, stuUser.getId(), collegeId, deptId, progId, schemeId,
                "ADMR-" + tag, "4KV24RP" + tag, "Report Student " + tag, secId);
        Long studentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdStudentIds.add(studentId);

        jdbcTemplate.update("""
                INSERT INTO mentor_assignments (student_id, mentor_employee_id, section_id, academic_year_id, assignment_type, effective_from, active)
                VALUES (?, ?, ?, ?, 'PRIMARY', '2025-08-01', TRUE)
                """, studentId, mentorEmpId, secId, ayId);

        // Two guardians: one with can_receive_reports=TRUE, one with can_receive_reports=FALSE
        jdbcTemplate.update("INSERT INTO guardians (full_name, phone) VALUES (?, '919900112233')", "Parent Consented " + tag);
        Long g1Id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdGuardianIds.add(g1Id);
        jdbcTemplate.update("INSERT INTO student_guardians (student_id, guardian_id, relationship, is_primary, can_receive_reports) VALUES (?, ?, 'FATHER', TRUE, TRUE)",
                studentId, g1Id);

        jdbcTemplate.update("INSERT INTO guardians (full_name, phone) VALUES (?, '919900112244')", "Parent NoConsent " + tag);
        Long g2Id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdGuardianIds.add(g2Id);
        jdbcTemplate.update("INSERT INTO student_guardians (student_id, guardian_id, relationship, is_primary, can_receive_reports) VALUES (?, ?, 'MOTHER', FALSE, FALSE)",
                studentId, g2Id);

        // Generate v1 & v2
        mockMvc.perform(post("/api/v1/reports/cards")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", studentId,
                                "academicYearId", ayId,
                                "semesterId", semId,
                                "reportType", "ACADEMIC_PROGRESS",
                                "mentorRemarks", "Initial progress check"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionNumber").value(1));

        MvcResult v2Res = mockMvc.perform(post("/api/v1/reports/cards")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", studentId,
                                "academicYearId", ayId,
                                "semesterId", semId,
                                "reportType", "ACADEMIC_PROGRESS",
                                "mentorRemarks", "Updated after IA2"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andReturn();

        Long docId = objectMapper.readTree(v2Res.getResponse().getContentAsString()).get("documentId").asLong();
        createdFiles.addAll(jdbcTemplate.queryForList("SELECT storage_path FROM report_documents WHERE report_card_version_id IN (SELECT id FROM report_card_versions WHERE report_card_id IN (SELECT id FROM report_cards WHERE student_id = ?))", String.class, studentId));

        // Share via WhatsApp
        MvcResult shareRes = mockMvc.perform(post("/api/v1/reports/documents/" + docId + "/share-whatsapp")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sendToStudent", true,
                                "sendToParents", true,
                                "expiresInHours", 24
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcomes.length()").value(3))
                .andReturn();

        JsonNode outcomes = objectMapper.readTree(shareRes.getResponse().getContentAsString()).get("outcomes");
        String downloadUrl = outcomes.get(0).get("secureDownloadUrl").asText();
        assertThat(outcomes.get(0).get("whatsappClickToChatUrl").asText()).startsWith("https://wa.me/919876543210");
        assertThat(outcomes.get(1).get("deliveryStatus").asText()).isEqualTo("CLICK_TO_CHAT_READY");
        assertThat(outcomes.get(2).get("deliveryStatus").asText()).isEqualTo("SKIPPED_NO_CONSENT");

        // Download with valid token succeeds -> %PDF
        MvcResult pdfRes = mockMvc.perform(get(downloadUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(pdfRes.getResponse().getContentAsByteArray(), 0, 4)).isEqualTo("%PDF");

        // Download without token -> 401; invalid token -> 403
        mockMvc.perform(get("/api/v1/reports/documents/" + docId + "/download"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/reports/documents/" + docId + "/download?token=badtoken"))
                .andExpect(status().isForbidden());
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
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", "TestPass@123!", "clientType", "API_CLIENT"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
