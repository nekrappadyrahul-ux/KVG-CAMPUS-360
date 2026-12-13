package edu.kvgce.campus360.backend.institution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class InstitutionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdLabIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAcademicYearIds = new ArrayList<>();
    private final List<Long> createdProgrammeIds = new ArrayList<>();
    private final List<Long> createdClassroomIds = new ArrayList<>();
    private final List<Long> createdOfficeIds = new ArrayList<>();
    private final List<Long> createdCampusIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdCollegeIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long id : createdLabIds) jdbcTemplate.update("DELETE FROM laboratories WHERE id = ?", id);
        for (Long id : createdSectionIds) jdbcTemplate.update("DELETE FROM sections WHERE id = ?", id);
        for (Long id : createdSemesterIds) jdbcTemplate.update("DELETE FROM semesters WHERE id = ?", id);
        for (Long id : createdAcademicYearIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", id);
        for (Long id : createdProgrammeIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", id);
        for (Long id : createdClassroomIds) jdbcTemplate.update("DELETE FROM classrooms WHERE id = ?", id);
        for (Long id : createdOfficeIds) jdbcTemplate.update("DELETE FROM offices WHERE id = ?", id);
        for (Long id : createdCampusIds) jdbcTemplate.update("DELETE FROM campuses WHERE id = ?", id);
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", id);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
        for (Long id : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", id);
        for (Long id : createdCollegeIds) jdbcTemplate.update("DELETE FROM colleges WHERE id = ?", id);
    }

    @Test
    void roleSeparationBetweenSuperAdminRegistrarPrincipalAndHodIsEnforced() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long kvgId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = 'KVGCE'", Long.class);
        assertThat(kvgId).isNotNull();

        String superAdminToken = createAndLogin("inst_sa_" + s, "SUPER_ADMIN", kvgId, null);
        String registrarToken = createAndLogin("inst_reg_" + s, "REGISTRAR", kvgId, null);
        String principalToken = createAndLogin("inst_prin_" + s, "PRINCIPAL", kvgId, null);
        String studentToken = createAndLogin("inst_stu_" + s, "STUDENT", kvgId, null);

        // 1. Only SUPER_ADMIN can create a new college; REGISTRAR and PRINCIPAL get 403
        String newCollegePayload = objectMapper.writeValueAsString(Map.of(
                "code", "TST" + s,
                "name", "Test Engineering College " + s,
                "shortName", "TEC" + s,
                "city", "Sullia",
                "state", "Karnataka"
        ));
        mockMvc.perform(post("/api/v1/institution/colleges")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newCollegePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/institution/colleges")
                        .header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newCollegePayload))
                .andExpect(status().isForbidden());

        MvcResult collegeRes = mockMvc.perform(post("/api/v1/institution/colleges")
                        .header("Authorization", "Bearer " + superAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newCollegePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("TST" + s))
                .andReturn();
        Long testCollegeId = objectMapper.readTree(collegeRes.getResponse().getContentAsString()).get("id").asLong();
        createdCollegeIds.add(testCollegeId);

        // 2. REGISTRAR creates two departments, campus, office, classroom, programme, academic year, semester
        Long deptAId = createDepartment(registrarToken, testCollegeId, "CSE" + s, "Computer Science");
        Long deptBId = createDepartment(registrarToken, testCollegeId, "ECE" + s, "Electronics");

        // PRINCIPAL can read college-wide structures, but CANNOT create/archive departments or create academic years
        mockMvc.perform(get("/api/v1/institution/departments")
                        .param("collegeId", String.valueOf(testCollegeId))
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(post("/api/v1/institution/departments/" + deptAId + "/archive")
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/institution/academic-years")
                        .header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId,
                                "yearLabel", "2026-27",
                                "startDate", "2026-08-01",
                                "endDate", "2027-06-30",
                                "current", true
                        ))))
                .andExpect(status().isForbidden());

        // Student cannot read college-wide admin structures
        mockMvc.perform(get("/api/v1/institution/colleges")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Registrar sets up campus, office, classroom, programme, academic year, semester
        MvcResult campusRes = mockMvc.perform(post("/api/v1/institution/campuses")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "code", "MAIN", "name", "Main Campus"))))
                .andExpect(status().isCreated())
                .andReturn();
        Long campusId = objectMapper.readTree(campusRes.getResponse().getContentAsString()).get("id").asLong();
        createdCampusIds.add(campusId);

        MvcResult officeRes = mockMvc.perform(post("/api/v1/institution/offices")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "code", "EXAM", "name", "Examination Section", "officeType", "EXAMINATION"))))
                .andExpect(status().isCreated())
                .andReturn();
        createdOfficeIds.add(objectMapper.readTree(officeRes.getResponse().getContentAsString()).get("id").asLong());

        MvcResult roomRes = mockMvc.perform(post("/api/v1/institution/classrooms")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "campusId", campusId, "roomCode", "LH-101",
                                "buildingName", "Academic Block", "capacity", 60, "roomType", "LECTURE"))))
                .andExpect(status().isCreated())
                .andReturn();
        createdClassroomIds.add(objectMapper.readTree(roomRes.getResponse().getContentAsString()).get("id").asLong());

        MvcResult progRes = mockMvc.perform(post("/api/v1/institution/programmes")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "departmentId", deptAId,
                                "code", "BECSE" + s, "name", "B.E. Computer Science",
                                "level", "UG", "durationYears", 4, "totalSemesters", 8, "intakeCapacity", 120))))
                .andExpect(status().isCreated())
                .andReturn();
        Long progId = objectMapper.readTree(progRes.getResponse().getContentAsString()).get("id").asLong();
        createdProgrammeIds.add(progId);

        MvcResult ayRes = mockMvc.perform(post("/api/v1/institution/academic-years")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "yearLabel", "2026-27",
                                "startDate", "2026-08-01", "endDate", "2027-06-30", "current", true))))
                .andExpect(status().isCreated())
                .andReturn();
        Long ayId = objectMapper.readTree(ayRes.getResponse().getContentAsString()).get("id").asLong();
        createdAcademicYearIds.add(ayId);

        MvcResult semRes = mockMvc.perform(post("/api/v1/institution/semesters")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "academicYearId", ayId, "programmeId", progId,
                                "semesterNumber", 3, "termType", "ODD"))))
                .andExpect(status().isCreated())
                .andReturn();
        Long semId = objectMapper.readTree(semRes.getResponse().getContentAsString()).get("id").asLong();
        createdSemesterIds.add(semId);

        mockMvc.perform(patch("/api/v1/institution/semesters/" + semId + "/status")
                        .param("status", "ACTIVE")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 3. HOD scoped strictly to Department A
        String hodAToken = createAndLogin("inst_hoda_" + s, "HOD", testCollegeId, deptAId);

        // HOD-A can read Dept A, create section in Dept A, create lab in Dept A, update Dept A name
        mockMvc.perform(get("/api/v1/institution/departments/" + deptAId)
                        .header("Authorization", "Bearer " + hodAToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/institution/departments/" + deptAId)
                        .header("Authorization", "Bearer " + hodAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "code", "CSE" + s,
                                "name", "Computer Science & Engineering", "departmentType", "ACADEMIC"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Computer Science & Engineering"));

        MvcResult secRes = mockMvc.perform(post("/api/v1/institution/sections")
                        .header("Authorization", "Bearer " + hodAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptAId, "programmeId", progId, "academicYearId", ayId,
                                "semesterNumber", 3, "sectionCode", "A", "batchLabel", "2025-29"))))
                .andExpect(status().isCreated())
                .andReturn();
        createdSectionIds.add(objectMapper.readTree(secRes.getResponse().getContentAsString()).get("id").asLong());

        MvcResult labRes = mockMvc.perform(post("/api/v1/institution/laboratories")
                        .header("Authorization", "Bearer " + hodAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptAId, "code", "DSL1", "name", "Data Structures Lab",
                                "buildingRoom", "CS-201", "capacity", 30))))
                .andExpect(status().isCreated())
                .andReturn();
        createdLabIds.add(objectMapper.readTree(labRes.getResponse().getContentAsString()).get("id").asLong());

        // HOD-A CANNOT access or mutate Department B (403 Forbidden)
        mockMvc.perform(get("/api/v1/institution/departments/" + deptBId)
                        .header("Authorization", "Bearer " + hodAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/institution/departments/" + deptBId)
                        .header("Authorization", "Bearer " + hodAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", testCollegeId, "code", "ECE" + s,
                                "name", "Tampered", "departmentType", "ACADEMIC"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/institution/laboratories")
                        .header("Authorization", "Bearer " + hodAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptBId, "code", "EC1", "name", "Unauthorized Lab"))))
                .andExpect(status().isForbidden());

        // 4. Registrar soft-archives and restores Department B and Programme, verified in audit logs
        mockMvc.perform(post("/api/v1/institution/departments/" + deptBId + "/archive")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.archivedAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/institution/departments/" + deptBId + "/restore")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(post("/api/v1/institution/programmes/" + progId + "/archive")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/v1/institution/programmes/" + progId + "/restore")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE entity_type = 'Department' AND entity_id = ?",
                Integer.class, String.valueOf(deptBId));
        assertThat(auditCount).isGreaterThanOrEqualTo(3);
    }

    private Long createDepartment(String token, Long collegeId, String code, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/institution/departments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "code", code, "name", name, "departmentType", "ACADEMIC"))))
                .andExpect(status().isCreated())
                .andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdDeptIds.add(id);
        return id;
    }

    private String createAndLogin(String username, String roleCode, Long collegeId, Long departmentId) throws Exception {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Missing role " + roleCode));
        User user = new User();
        user.setUsername(username);
        user.setEmail(username.toLowerCase() + "@kvgce.local");
        user.setPasswordHash(passwordEncoder.encode("Phase2Strong#2026!"));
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

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username,
                                "password", "Phase2Strong#2026!",
                                "clientType", "API_CLIENT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(login.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
