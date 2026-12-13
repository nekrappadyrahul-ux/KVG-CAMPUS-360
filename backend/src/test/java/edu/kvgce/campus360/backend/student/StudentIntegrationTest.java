package edu.kvgce.campus360.backend.student;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class StudentIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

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
        for (Long stId : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM mentor_assignments WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM student_guardians WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", stId);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", stId);
        }
        for (Long gId : createdGuardianIds) {
            jdbcTemplate.update("DELETE FROM guardians WHERE id = ?", gId);
        }
        for (Long empId : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM department_assignments WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM employment_records WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM staff_profiles WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM employees WHERE id = ?", empId);
        }
        for (Long userId : createdUserIds) {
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
    void studentParentAndMentorIdorIsolationAndBulkImportWorkEndToEnd() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long kvgId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = 'KVGCE'", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022'", Long.class);
        assertThat(kvgId).isNotNull();
        assertThat(schemeId).isNotNull();

        String regToken = createAndLogin("stu_reg_" + s, "REGISTRAR", kvgId, null);

        Long cseId = createDept(regToken, kvgId, "CS" + s, "CSE");
        Long progId = createProgramme(regToken, kvgId, cseId, "BECS" + s, "B.E. CSE");
        Long ayId = createAcademicYear(regToken, kvgId, "2026-" + s);
        Long secId = createSection(regToken, cseId, progId, ayId, 3, "A");

        // Onboard faculty mentor
        JsonNode mentorEmp = onboardFaculty(regToken, kvgId, "MNT-" + s, "Prof. Mentor", "mnt." + s + "@kvgce.local", cseId, "stu_mnt_" + s);
        long mentorEmpId = mentorEmp.get("id").asLong();
        createdEmployeeIds.add(mentorEmpId);
        createdUserIds.add(mentorEmp.get("userId").asLong());

        // Register Student 1 (assigned to mentor) and Student 2 (not assigned to mentor)
        JsonNode s1 = registerStudent(regToken, kvgId, cseId, progId, schemeId, secId,
                "ADM-1-" + s, "4KV25CS001-" + s, "Aarav Shetty", "stu1_" + s);
        long s1Id = s1.get("id").asLong();
        createdStudentIds.add(s1Id);
        createdUserIds.add(s1.get("userId").asLong());

        JsonNode s2 = registerStudent(regToken, kvgId, cseId, progId, schemeId, secId,
                "ADM-2-" + s, "4KV25CS002-" + s, "Meera Hegde", "stu2_" + s);
        long s2Id = s2.get("id").asLong();
        createdStudentIds.add(s2Id);
        createdUserIds.add(s2.get("userId").asLong());

        // Link Parent 1 strictly to Student 1
        MvcResult gRes = mockMvc.perform(post("/api/v1/students/" + s1Id + "/guardians")
                        .header("Authorization", "Bearer " + regToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("fullName", "Ramesh Shetty"),
                                Map.entry("phone", "984500" + s.substring(0, 4)),
                                Map.entry("email", "par1_" + s + "@kvgce.local"),
                                Map.entry("relationship", "FATHER"),
                                Map.entry("primary", true),
                                Map.entry("canViewAcademics", true),
                                Map.entry("canViewFees", true),
                                Map.entry("canReceiveReports", true),
                                Map.entry("communicationConsent", true),
                                Map.entry("verified", true),
                                Map.entry("createParentAccount", true),
                                Map.entry("username", "par1_" + s),
                                Map.entry("initialPassword", "ParentPass#2026!")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode gJson = objectMapper.readTree(gRes.getResponse().getContentAsString());
        createdGuardianIds.add(gJson.get("guardianId").asLong());
        createdUserIds.add(gJson.get("userId").asLong());

        // Assign Mentor to Student 1 ONLY
        mockMvc.perform(post("/api/v1/mentors/assignments")
                        .header("Authorization", "Bearer " + regToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", s1Id,
                                "mentorEmployeeId", mentorEmpId,
                                "sectionId", secId,
                                "academicYearId", ayId,
                                "assignmentType", "PRIMARY",
                                "effectiveFrom", "2026-08-01"
                        ))))
                .andExpect(status().isCreated());

        // 1. STUDENT 1 isolation: can read /me and own ID, CANNOT read Student 2 (403)
        String s1Token = login("stu1_" + s, "StudentPass#2026!");
        mockMvc.perform(get("/api/v1/students/me").header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(s1Id));
        mockMvc.perform(get("/api/v1/students/" + s1Id).header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/" + s2Id).header("Authorization", "Bearer " + s1Token))
                .andExpect(status().isForbidden());

        // 2. PARENT 1 isolation: sees ONLY Student 1, gets 403 on Student 2
        String p1Token = login("par1_" + s, "ParentPass#2026!");
        mockMvc.perform(get("/api/v1/students/parent/linked").header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(s1Id));
        mockMvc.perform(get("/api/v1/students/" + s2Id).header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isForbidden());

        // 3. MENTOR isolation: sees ONLY Student 1 in /my-mentees, gets 403 on Student 2
        String mToken = login("stu_mnt_" + s, "StaffInit#2026!");
        mockMvc.perform(get("/api/v1/mentors/my-mentees").header("Authorization", "Bearer " + mToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(s1Id));
        mockMvc.perform(get("/api/v1/students/" + s1Id).header("Authorization", "Bearer " + mToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/" + s2Id).header("Authorization", "Bearer " + mToken))
                .andExpect(status().isForbidden());

        // 4. Bulk Excel import skips duplicate ADM-1 and imports ADM-3
        byte[] xlsx;
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Students");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("AdmissionNo");
            h.createCell(1).setCellValue("FullName");
            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("ADM-1-" + s);
            r1.createCell(1).setCellValue("Duplicate Student");
            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("ADM-3-" + s);
            r2.createCell(1).setCellValue("Vikram Kamath");
            r2.createCell(4).setCellValue("2026");
            r2.createCell(5).setCellValue("KCET");
            wb.write(out);
            xlsx = out.toByteArray();
        }
        MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsx);

        mockMvc.perform(multipart("/api/v1/students/bulk-import")
                        .file(file)
                        .param("collegeId", String.valueOf(kvgId))
                        .param("departmentId", String.valueOf(cseId))
                        .param("programmeId", String.valueOf(progId))
                        .param("schemeId", String.valueOf(schemeId))
                        .header("Authorization", "Bearer " + regToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount").value(1))
                .andExpect(jsonPath("$.skippedCount").value(1));

        Long s3Id = jdbcTemplate.queryForObject(
                "SELECT id FROM students WHERE admission_number = ?", Long.class, "ADM-3-" + s);
        createdStudentIds.add(s3Id);
    }

    private Long createDept(String token, Long collegeId, String code, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/departments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "code", code, "name", name, "departmentType", "ACADEMIC"))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdDeptIds.add(id);
        return id;
    }

    private Long createProgramme(String token, Long collegeId, Long deptId, String code, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/programmes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "departmentId", deptId, "code", code, "name", name,
                                "level", "UG", "durationYears", 4, "totalSemesters", 8))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdProgrammeIds.add(id);
        return id;
    }

    private Long createAcademicYear(String token, Long collegeId, String label) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/academic-years")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "yearLabel", label,
                                "startDate", "2026-08-01", "endDate", "2027-06-30", "current", false))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdAcademicYearIds.add(id);
        return id;
    }

    private Long createSection(String token, Long deptId, Long progId, Long ayId, int sem, String code) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/sections")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptId, "programmeId", progId, "academicYearId", ayId,
                                "semesterNumber", sem, "sectionCode", code))))
                .andExpect(status().isCreated()).andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdSectionIds.add(id);
        return id;
    }

    private JsonNode onboardFaculty(String token, Long collegeId, String code, String name, String email, Long deptId, String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/staff")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId),
                                Map.entry("employeeCode", code),
                                Map.entry("fullName", name),
                                Map.entry("officialEmail", email),
                                Map.entry("joiningDate", "2026-07-01"),
                                Map.entry("employmentType", "PERMANENT"),
                                Map.entry("staffCategory", "TEACHING"),
                                Map.entry("departmentId", deptId),
                                Map.entry("createLoginAccount", true),
                                Map.entry("username", username),
                                Map.entry("initialPassword", "StaffInit#2026!"),
                                Map.entry("initialRoleCode", "FACULTY")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private JsonNode registerStudent(
            String token, Long collegeId, Long deptId, Long progId, Long schemeId, Long secId,
            String admNo, String usn, String name, String username
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId),
                                Map.entry("departmentId", deptId),
                                Map.entry("programmeId", progId),
                                Map.entry("schemeId", schemeId),
                                Map.entry("admissionNumber", admNo),
                                Map.entry("usn", usn),
                                Map.entry("fullName", name),
                                Map.entry("admissionYear", 2025),
                                Map.entry("entryType", "REGULAR"),
                                Map.entry("admissionQuota", "KCET"),
                                Map.entry("currentSemester", 3),
                                Map.entry("currentSectionId", secId),
                                Map.entry("hostelResident", false),
                                Map.entry("createLoginAccount", true),
                                Map.entry("username", username),
                                Map.entry("initialPassword", "StudentPass#2026!")
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private String createAndLogin(String username, String roleCode, Long collegeId, Long departmentId) throws Exception {
        Role role = roleRepository.findByCode(roleCode).orElseThrow();
        User user = new User();
        user.setUsername(username);
        user.setEmail(username.toLowerCase() + "@kvgce.local");
        user.setPasswordHash(passwordEncoder.encode("Phase4Strong#2026!"));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(false);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());

        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(role);
        ur.setCollegeId(collegeId);
        ur.setDepartmentId(departmentId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);
        return login(username, "Phase4Strong#2026!");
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
