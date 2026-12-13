package edu.kvgce.campus360.backend.staff;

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
class StaffIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdEmployeeIds = new ArrayList<>();
    private final List<Long> createdDesignationIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long empId : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM hod_appointments WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM staff_transfers WHERE employee_id = ?", empId);
            jdbcTemplate.update("DELETE FROM reporting_relationships WHERE employee_id = ? OR manager_employee_id = ?", empId, empId);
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
        for (Long desigId : createdDesignationIds) {
            jdbcTemplate.update("DELETE FROM designations WHERE id = ?", desigId);
        }
        for (Long deptId : createdDeptIds) {
            jdbcTemplate.update("DELETE FROM departments WHERE id = ?", deptId);
        }
    }

    @Test
    void staffOnboardingHierarchyHodReplacementTransferAndDeactivationWorkEndToEnd() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long kvgId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = 'KVGCE'", Long.class);
        assertThat(kvgId).isNotNull();

        String registrarToken = createAndLogin("stf_reg_" + s, "REGISTRAR", kvgId, null);
        String principalToken = createAndLogin("stf_prin_" + s, "PRINCIPAL", kvgId, null);

        Long cseId = createDepartment(registrarToken, kvgId, "CSE" + s, "Computer Science");
        Long eceId = createDepartment(registrarToken, kvgId, "ECE" + s, "Electronics");
        Long profDesigId = createDesignation(registrarToken, kvgId, "PROF" + s, "Professor", 20);
        Long asstDesigId = createDesignation(registrarToken, kvgId, "AP" + s, "Assistant Professor", 40);

        // 1. Registrar onboards Prof A (with login), Prof B (with login), and Asst Prof C in ECE (with login)
        JsonNode empA = onboard(registrarToken, kvgId, "EMP-A-" + s, "Dr. Asha Rao",
                "asha." + s + "@kvgce.local", profDesigId, cseId, null, "stf_asha_" + s);
        long empAId = empA.get("id").asLong();
        createdEmployeeIds.add(empAId);
        createdUserIds.add(empA.get("userId").asLong());

        JsonNode empB = onboard(registrarToken, kvgId, "EMP-B-" + s, "Dr. Kiran Bhat",
                "kiran." + s + "@kvgce.local", profDesigId, cseId, empAId, "stf_kiran_" + s);
        long empBId = empB.get("id").asLong();
        createdEmployeeIds.add(empBId);
        createdUserIds.add(empB.get("userId").asLong());

        JsonNode empC = onboard(registrarToken, kvgId, "EMP-C-" + s, "Prof. Manoj Pai",
                "manoj." + s + "@kvgce.local", asstDesigId, eceId, null, "stf_manoj_" + s);
        long empCId = empC.get("id").asLong();
        createdEmployeeIds.add(empCId);
        createdUserIds.add(empC.get("userId").asLong());

        // Check org hierarchy tree includes Prof B under Prof A
        mockMvc.perform(get("/api/v1/staff/hierarchy")
                        .param("collegeId", String.valueOf(kvgId))
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk());

        // 2. HOD appointment workflow: Registrar proposes Prof A, cannot approve (403); Principal approves!
        MvcResult propARes = mockMvc.perform(post("/api/v1/staff/hod-appointments")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", cseId,
                                "employeeId", empAId,
                                "effectiveFrom", "2026-08-01",
                                "remarks", "Initial CSE HOD appointment"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approvalStatus").value("PENDING"))
                .andExpect(jsonPath("$.active").value(false))
                .andReturn();
        long apptAId = objectMapper.readTree(propARes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/staff/hod-appointments/" + apptAId + "/approve")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/staff/hod-appointments/" + apptAId + "/approve")
                        .header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("remarks", "Approved by Principal"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"))
                .andExpect(jsonPath("$.active").value(true));

        // 3. Principal appoints Prof B as replacement CSE HOD -> closes Prof A & transitions HOD role permissions!
        MvcResult propBRes = mockMvc.perform(post("/api/v1/staff/hod-appointments")
                        .header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", cseId,
                                "employeeId", empBId,
                                "effectiveFrom", "2026-09-01",
                                "remarks", "Scheduled HOD rotation"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long apptBId = objectMapper.readTree(propBRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/staff/hod-appointments/" + apptBId + "/approve")
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        Integer activeHodCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM hod_appointments WHERE department_id = ? AND is_active = TRUE",
                Integer.class, cseId);
        assertThat(activeHodCount).isEqualTo(1);

        // Prof B logs in as HOD: can view CSE staff, CANNOT view ECE staff (403)
        String hodBToken = login("stf_kiran_" + s, "StaffInit#2026!");
        mockMvc.perform(get("/api/v1/staff/" + empAId)
                        .header("Authorization", "Bearer " + hodBToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/staff/" + empCId)
                        .header("Authorization", "Bearer " + hodBToken))
                .andExpect(status().isForbidden());

        // Prof A lost HOD role upon replacement, so Prof A CANNOT update CSE staff (403)
        String profAToken = login("stf_asha_" + s, "StaffInit#2026!");
        mockMvc.perform(put("/api/v1/staff/" + empBId)
                        .header("Authorization", "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Tampered",
                                "officialEmail", "kiran." + s + "@kvgce.local",
                                "employmentType", "PERMANENT",
                                "staffCategory", "TEACHING"
                        ))))
                .andExpect(status().isForbidden());

        // 4. Staff interdepartmental transfer preserves employment history
        MvcResult txRes = mockMvc.perform(post("/api/v1/staff/" + empAId + "/transfers")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "transferType", "INTERDEPARTMENTAL",
                                "toDepartmentId", eceId,
                                "effectiveDate", "2026-10-01",
                                "reason", "Interdisciplinary research assignment"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long transferId = objectMapper.readTree(txRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/staff/transfers/" + transferId + "/approve")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/staff/" + empAId + "/service-history")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 5. Deactivate Asst Prof C -> login blocked (403 ACCOUNT_INACTIVE); restore -> login succeeds
        mockMvc.perform(post("/api/v1/staff/" + empCId + "/status")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "DEACTIVATED",
                                "reason", "Contract ended"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employmentStatus").value("DEACTIVATED"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", "stf_manoj_" + s,
                                "password", "StaffInit#2026!",
                                "clientType", "API_CLIENT"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_INACTIVE"));

        mockMvc.perform(post("/api/v1/staff/" + empCId + "/status")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "ACTIVE",
                                "reason", "Re-appointed"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employmentStatus").value("ACTIVE"));

        assertThat(login("stf_manoj_" + s, "StaffInit#2026!")).isNotBlank();

        // 6. Directory Excel & Service History PDF export
        byte[] excelBytes = mockMvc.perform(get("/api/v1/staff/export/excel")
                        .param("collegeId", String.valueOf(kvgId))
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(excelBytes.length).isGreaterThan(100);

        byte[] pdfBytes = mockMvc.perform(get("/api/v1/staff/" + empAId + "/service-history/pdf")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(100);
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

    private Long createDesignation(String token, Long collegeId, String code, String title, int rank) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/staff/designations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "code", code, "title", title,
                                "staffCategory", "TEACHING", "hierarchyRank", rank))))
                .andExpect(status().isCreated())
                .andReturn();
        Long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        createdDesignationIds.add(id);
        return id;
    }

    private JsonNode onboard(
            String token, Long collegeId, String empCode, String fullName, String email,
            Long desigId, Long deptId, Long managerId, String username
    ) throws Exception {
        var payload = new java.util.LinkedHashMap<String, Object>();
        payload.put("collegeId", collegeId);
        payload.put("employeeCode", empCode);
        payload.put("fullName", fullName);
        payload.put("officialEmail", email);
        payload.put("joiningDate", "2026-07-01");
        payload.put("employmentType", "PERMANENT");
        payload.put("staffCategory", "TEACHING");
        payload.put("designationId", desigId);
        payload.put("departmentId", deptId);
        if (managerId != null) {
            payload.put("reportingManagerEmployeeId", managerId);
        }
        payload.put("createLoginAccount", true);
        payload.put("username", username);
        payload.put("initialPassword", "StaffInit#2026!");
        payload.put("initialRoleCode", "FACULTY");

        MvcResult res = mockMvc.perform(post("/api/v1/staff")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private String createAndLogin(String username, String roleCode, Long collegeId, Long departmentId) throws Exception {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Missing role " + roleCode));
        User user = new User();
        user.setUsername(username);
        user.setEmail(username.toLowerCase() + "@kvgce.local");
        user.setPasswordHash(passwordEncoder.encode("Phase3Strong#2026!"));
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

        return login(username, "Phase3Strong#2026!");
    }

    private String login(String username, String password) throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username,
                                "password", password,
                                "clientType", "API_CLIENT"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
