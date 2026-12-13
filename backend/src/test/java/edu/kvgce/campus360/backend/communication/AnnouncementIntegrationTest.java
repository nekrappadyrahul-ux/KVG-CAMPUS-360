package edu.kvgce.campus360.backend.communication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class AnnouncementIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdAnnouncementIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdGuardianIds = new ArrayList<>();
    private final List<Long> createdEmployeeIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdAcademicYearIds = new ArrayList<>();
    private final List<Long> createdProgrammeIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long aId : createdAnnouncementIds) {
            jdbcTemplate.update("DELETE FROM announcement_revisions WHERE announcement_id = ?", aId);
            jdbcTemplate.update("DELETE FROM announcement_recipients WHERE announcement_id = ?", aId);
            jdbcTemplate.update("DELETE FROM announcement_targets WHERE announcement_id = ?", aId);
            jdbcTemplate.update("DELETE FROM announcements WHERE id = ?", aId);
        }
        for (Long stId : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM mentor_assignments WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM student_guardians WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", stId);
        }
        for (Long gId : createdGuardianIds) jdbcTemplate.update("DELETE FROM guardians WHERE id = ?", gId);
        for (Long empId : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM department_assignments WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM employment_records WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM staff_profiles WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM employees WHERE id = ?", empId);
        }
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM notification_delivery_logs WHERE notification_id IN (SELECT id FROM notifications WHERE recipient_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM notifications WHERE recipient_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
        for (Long secId : createdSectionIds) jdbcTemplate.update("DELETE FROM sections WHERE id = ?", secId);
        for (Long ayId : createdAcademicYearIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", ayId);
        for (Long progId : createdProgrammeIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", progId);
        for (Long deptId : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", deptId);
    }

    @Test
    void collegeWideAndSectionScopedAnnouncementsDeliverAccuratelyWithoutCrossSectionLeaks() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long kvgId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = 'KVGCE'", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022'", Long.class);

        String regToken = createAndLogin("ann_reg_" + s, "REGISTRAR", kvgId, null);
        Long cseId = createDept(regToken, kvgId, "CS" + s, "CSE");
        Long progId = createProg(regToken, kvgId, cseId, "BECS" + s);
        Long ayId = createAy(regToken, kvgId, "2026-" + s);
        Long secAId = createSec(regToken, cseId, progId, ayId, 4, "A");
        Long secBId = createSec(regToken, cseId, progId, ayId, 4, "B");

        JsonNode mentor = onboardFaculty(regToken, kvgId, "ANN-M-" + s, cseId, "ann_mnt_" + s);
        long mentorEmpId = mentor.get("id").asLong();
        createdEmployeeIds.add(mentorEmpId);
        createdUserIds.add(mentor.get("userId").asLong());

        JsonNode stuA = registerStu(regToken, kvgId, cseId, progId, schemeId, secAId, "ANN-A-" + s, "Student A", "ann_sa_" + s);
        long stuAId = stuA.get("id").asLong();
        createdStudentIds.add(stuAId);
        createdUserIds.add(stuA.get("userId").asLong());

        JsonNode stuB = registerStu(regToken, kvgId, cseId, progId, schemeId, secBId, "ANN-B-" + s, "Student B", "ann_sb_" + s);
        createdStudentIds.add(stuB.get("id").asLong());
        createdUserIds.add(stuB.get("userId").asLong());

        // Link verified parent to Student A
        MvcResult gRes = mockMvc.perform(post("/api/v1/students/" + stuAId + "/guardians")
                        .header("Authorization", "Bearer " + regToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("fullName", "Parent A"),
                                Map.entry("phone", "980000" + s.substring(0, 4)),
                                Map.entry("email", "ann_pa_" + s + "@kvgce.local"),
                                Map.entry("relationship", "MOTHER"),
                                Map.entry("primary", true),
                                Map.entry("canViewAcademics", true),
                                Map.entry("canViewFees", true),
                                Map.entry("canReceiveReports", true),
                                Map.entry("communicationConsent", true),
                                Map.entry("verified", true),
                                Map.entry("createParentAccount", true),
                                Map.entry("username", "ann_pa_" + s),
                                Map.entry("initialPassword", "ParentPass#2026!")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode gJson = objectMapper.readTree(gRes.getResponse().getContentAsString());
        createdGuardianIds.add(gJson.get("guardianId").asLong());
        createdUserIds.add(gJson.get("userId").asLong());

        // Assign Mentor to Student A in Section A
        mockMvc.perform(post("/api/v1/mentors/assignments")
                        .header("Authorization", "Bearer " + regToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", stuAId, "mentorEmployeeId", mentorEmpId,
                                "sectionId", secAId, "academicYearId", ayId,
                                "assignmentType", "PRIMARY", "effectiveFrom", "2026-08-01"))))
                .andExpect(status().isCreated());

        // 1. Mentor cannot publish ENTIRE_COLLEGE or Section B (403)
        String mentorToken = login("ann_mnt_" + s, "StaffInit#2026!");
        mockMvc.perform(post("/api/v1/announcements")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", kvgId, "title", "Illegal College Notice", "message", "Nope",
                                "category", "GENERAL", "priority", "NORMAL",
                                "pinned", false, "acknowledgementRequired", false, "publishImmediately", true, "sendEmailNotification", false,
                                "targets", List.of(Map.of("audienceType", "ENTIRE_COLLEGE", "includeParents", false))
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/announcements")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", kvgId, "title", "Illegal Sec B Notice", "message", "Nope",
                                "category", "ACADEMIC", "priority", "NORMAL",
                                "pinned", false, "acknowledgementRequired", false, "publishImmediately", true, "sendEmailNotification", false,
                                "targets", List.of(Map.of("audienceType", "SECTION", "sectionId", secBId, "includeParents", false))
                        ))))
                .andExpect(status().isForbidden());

        // 2. Mentor publishes Section A notice with includeParents=true & sendEmailNotification=true (logs NOT_CONFIGURED honestly)
        MvcResult secARes = mockMvc.perform(post("/api/v1/announcements")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", kvgId),
                                Map.entry("title", "Section A Lab Schedule"),
                                Map.entry("message", "CSE Sem 4 Section A Lab starts at 9 AM."),
                                Map.entry("category", "ACADEMIC"),
                                Map.entry("priority", "HIGH"),
                                Map.entry("pinned", true),
                                Map.entry("acknowledgementRequired", true),
                                Map.entry("publishImmediately", true),
                                Map.entry("sendEmailNotification", true),
                                Map.entry("targets", List.of(Map.of(
                                        "audienceType", "SECTION",
                                        "sectionId", secAId,
                                        "includeParents", true
                                )))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.recipientCount").value(3)) // Student A + Parent A + Mentor
                .andReturn();
        long secAAnnId = objectMapper.readTree(secARes.getResponse().getContentAsString()).get("id").asLong();
        createdAnnouncementIds.add(secAAnnId);

        // Edit creates revision #1
        mockMvc.perform(put("/api/v1/announcements/" + secAAnnId)
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Section A Lab Schedule (Updated)",
                                "message", "CSE Sem 4 Section A Lab starts at 9:30 AM.",
                                "category", "ACADEMIC", "priority", "HIGH", "pinned", true))))
                .andExpect(status().isOk());
        Integer revCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM announcement_revisions WHERE announcement_id = ?", Integer.class, secAAnnId);
        assertThat(revCount).isEqualTo(1);

        // Student A & Parent A receive it and mark read+acknowledge; Student B sees 0!
        String stuAToken = login("ann_sa_" + s, "StudentPass#2026!");
        String stuBToken = login("ann_sb_" + s, "StudentPass#2026!");
        String parAToken = login("ann_pa_" + s, "ParentPass#2026!");

        mockMvc.perform(get("/api/v1/announcements/my-feed").header("Authorization", "Bearer " + stuAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(post("/api/v1/announcements/" + secAAnnId + "/read")
                        .param("acknowledge", "true")
                        .header("Authorization", "Bearer " + stuAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledgedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/announcements/my-feed").header("Authorization", "Bearer " + parAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/announcements/my-feed").header("Authorization", "Bearer " + stuBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // 3. Registrar publishes college-wide announcement -> Student B now receives it too!
        MvcResult colRes = mockMvc.perform(post("/api/v1/announcements")
                        .header("Authorization", "Bearer " + regToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", kvgId),
                                Map.entry("title", "Annual College Tech Fest"),
                                Map.entry("message", "All students and staff invited."),
                                Map.entry("category", "EVENTS"),
                                Map.entry("priority", "NORMAL"),
                                Map.entry("pinned", false),
                                Map.entry("acknowledgementRequired", false),
                                Map.entry("publishImmediately", true),
                                Map.entry("sendEmailNotification", false),
                                Map.entry("targets", List.of(Map.of("audienceType", "ENTIRE_COLLEGE", "includeParents", false)))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        createdAnnouncementIds.add(objectMapper.readTree(colRes.getResponse().getContentAsString()).get("id").asLong());

        mockMvc.perform(get("/api/v1/announcements/my-feed").header("Authorization", "Bearer " + stuBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/notifications")
                        .param("unreadOnly", "true")
                        .header("Authorization", "Bearer " + stuBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    private Long createDept(String token, Long collegeId, String code, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/departments")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "code", code, "name", name, "departmentType", "ACADEMIC"))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdDeptIds.add(id);
        return id;
    }

    private Long createProg(String token, Long collegeId, Long deptId, String code) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/programmes")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "departmentId", deptId, "code", code,
                                "name", "B.E. CSE", "level", "UG", "durationYears", 4, "totalSemesters", 8))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdProgrammeIds.add(id);
        return id;
    }

    private Long createAy(String token, Long collegeId, String label) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/academic-years")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "yearLabel", label,
                                "startDate", "2026-08-01", "endDate", "2027-06-30", "current", false))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdAcademicYearIds.add(id);
        return id;
    }

    private Long createSec(String token, Long deptId, Long progId, Long ayId, int sem, String code) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/sections")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptId, "programmeId", progId, "academicYearId", ayId,
                                "semesterNumber", sem, "sectionCode", code))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdSectionIds.add(id);
        return id;
    }

    private JsonNode onboardFaculty(String token, Long collegeId, String code, Long deptId, String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/staff")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId), Map.entry("employeeCode", code),
                                Map.entry("fullName", "Mentor Staff"), Map.entry("officialEmail", username + "@kvgce.local"),
                                Map.entry("joiningDate", "2026-07-01"), Map.entry("employmentType", "PERMANENT"),
                                Map.entry("staffCategory", "TEACHING"), Map.entry("departmentId", deptId),
                                Map.entry("createLoginAccount", true), Map.entry("username", username),
                                Map.entry("initialPassword", "StaffInit#2026!"), Map.entry("initialRoleCode", "FACULTY")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private JsonNode registerStu(String token, Long collegeId, Long deptId, Long progId, Long schemeId, Long secId,
                                 String admNo, String name, String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId), Map.entry("departmentId", deptId),
                                Map.entry("programmeId", progId), Map.entry("schemeId", schemeId),
                                Map.entry("admissionNumber", admNo), Map.entry("fullName", name),
                                Map.entry("admissionYear", 2025), Map.entry("entryType", "REGULAR"),
                                Map.entry("currentSemester", 4), Map.entry("currentSectionId", secId),
                                Map.entry("hostelResident", false), Map.entry("createLoginAccount", true),
                                Map.entry("username", username), Map.entry("initialPassword", "StudentPass#2026!")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private String createAndLogin(String username, String roleCode, Long collegeId, Long deptId) throws Exception {
        Role role = roleRepository.findByCode(roleCode).orElseThrow();
        User user = new User();
        user.setUsername(username);
        user.setEmail(username.toLowerCase() + "@kvgce.local");
        user.setPasswordHash(passwordEncoder.encode("Phase5Strong#2026!"));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(false);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        UserRole ur = new UserRole();
        ur.setUser(saved); ur.setRole(role); ur.setCollegeId(collegeId); ur.setDepartmentId(deptId);
        ur.setEffectiveFrom(LocalDate.now()); ur.setActive(true);
        userRoleRepository.save(ur);
        return login(username, "Phase5Strong#2026!");
    }

    private String login(String username, String password) throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", password, "clientType", "API_CLIENT"))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
