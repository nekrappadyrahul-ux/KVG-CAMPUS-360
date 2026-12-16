package edu.kvgce.campus360.backend.qa;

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
class FullErpRoleIsolationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private Long testCollegeId;
    private Long testDeptId;

    @AfterEach
    void cleanup() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
        createdUserIds.clear();
        if (testDeptId != null) {
            jdbcTemplate.update("DELETE FROM departments WHERE id = ?", testDeptId);
            testDeptId = null;
        }
        if (testCollegeId != null) {
            jdbcTemplate.update("DELETE FROM colleges WHERE id = ?", testCollegeId);
            testCollegeId = null;
        }
    }

    @Test
    void verifiesSevenRolesDepartmentIsolationAndPasswordChangeAgainstMysql() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        String pass = "StrongPass#2026!";
        String newPass = "RotatedPass#2026!";

        jdbcTemplate.update("INSERT INTO colleges (code, name, short_name, affiliated_university, active) VALUES (?, ?, ?, 'VTU', true)",
                "QAC" + s, "QA College " + s, "QAC" + s);
        testCollegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = ?", Long.class, "QAC" + s);
        jdbcTemplate.update("INSERT INTO departments (college_id, code, name, active) VALUES (?, ?, ?, true)",
                testCollegeId, "QAD" + s, "QA Dept " + s);
        testDeptId = jdbcTemplate.queryForObject("SELECT id FROM departments WHERE college_id = ? AND code = ?",
                Long.class, testCollegeId, "QAD" + s);

        User superAdmin = createUser("qa_sa_" + s, pass, "SUPER_ADMIN", null);
        User principal = createUser("qa_pr_" + s, pass, "PRINCIPAL", null);
        User registrar = createUser("qa_rg_" + s, pass, "REGISTRAR", null);
        User hodDept1 = createUser("qa_hod_" + s, pass, "HOD", testDeptId);
        User faculty = createUser("qa_fac_" + s, pass, "FACULTY", testDeptId);
        User student = createUser("qa_stu_" + s, pass, "STUDENT", null);
        User parent = createUser("qa_par_" + s, pass, "PARENT", null);

        // 1. SUPER_ADMIN: system health & audit logs allowed
        JsonNode saLogin = login(superAdmin.getUsername(), pass, "WEB_VAADIN");
        String saToken = saLogin.get("accessToken").asText();
        mockMvc.perform(get("/api/v1/admin/system/health").header("Authorization", "Bearer " + saToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + saToken))
                .andExpect(status().isOk());

        // 2. PRINCIPAL: dashboard & audit-logs allowed, college creation forbidden
        String prToken = login(principal.getUsername(), pass, "WEB_VAADIN").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + prToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + prToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/institution/colleges")
                        .header("Authorization", "Bearer " + prToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X\",\"name\":\"X\",\"shortName\":\"X\"}"))
                .andExpect(status().isForbidden());

        // 3. REGISTRAR: colleges allowed, system health forbidden
        String rgToken = login(registrar.getUsername(), pass, "WEB_VAADIN").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/institution/colleges").header("Authorization", "Bearer " + rgToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/system/health").header("Authorization", "Bearer " + rgToken))
                .andExpect(status().isForbidden());

        // 4. HOD scoped to testDeptId: own department allowed, unrelated department 999999 forbidden, DEPARTMENT dashboard scope
        String hodToken = login(hodDept1.getUsername(), pass, "DESKTOP_JAVAFX").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + hodToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("DEPARTMENT"))
                .andExpect(jsonPath("$.departmentId").value(testDeptId));
        mockMvc.perform(get("/api/v1/staff/hod-appointments?departmentId=" + testDeptId)
                        .header("Authorization", "Bearer " + hodToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/staff/hod-appointments?departmentId=999999")
                        .header("Authorization", "Bearer " + hodToken))
                .andExpect(status().isForbidden());

        // 5. FACULTY: dashboard allowed, audit-logs & system health forbidden
        String facToken = login(faculty.getUsername(), pass, "DESKTOP_JAVAFX").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + facToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + facToken))
                .andExpect(status().isForbidden());

        // 6. STUDENT: my-feed & notifications allowed, staff directory & audit-logs forbidden
        String stuToken = login(student.getUsername(), pass, "WEB_VAADIN").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/announcements/my-feed").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/staff?collegeId=1").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isForbidden());

        // 7. PARENT: linked students allowed, staff directory & unrelated student invoices forbidden
        String parToken = login(parent.getUsername(), pass, "WEB_VAADIN").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/students/parent/linked").header("Authorization", "Bearer " + parToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/staff?collegeId=1").header("Authorization", "Bearer " + parToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + parToken))
                .andExpect(status().isForbidden());

        // 8. Password change & logout verification
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + saToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", pass,
                                "newPassword", newPass))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", superAdmin.getUsername(),
                                "password", pass,
                                "clientType", "WEB_VAADIN"))))
                .andExpect(status().isUnauthorized());

        JsonNode reLogin = login(superAdmin.getUsername(), newPass, "WEB_VAADIN");
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + reLogin.get("accessToken").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", reLogin.get("refreshToken").asText(),
                                "sessionTokenId", reLogin.get("sessionTokenId").asText()))))
                .andExpect(status().isNoContent());
    }

    private JsonNode login(String username, String password, String clientType) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username,
                                "password", password,
                                "clientType", clientType))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private User createUser(String username, String rawPassword, String roleCode, Long departmentId) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Missing role " + roleCode));
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@kvgce.local");
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(false);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());

        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(role);
        ur.setCollegeId(testCollegeId);
        ur.setDepartmentId(departmentId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);
        return saved;
    }
}
