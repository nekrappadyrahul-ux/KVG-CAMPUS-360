package edu.kvgce.campus360.backend.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class Phase15IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdRequestIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long rid : createdRequestIds) {
            jdbcTemplate.update("DELETE FROM grievances WHERE service_request_id = ?", rid);
            jdbcTemplate.update("DELETE FROM service_requests WHERE id = ?", rid);
        }
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", id);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
    }

    @Test
    void shouldIsolateSensitiveGrievancesServeRealDashboardsAndScopeGlobalSearch() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);

        String stu1Token = loginWithUser("srstu1_" + tag, "STUDENT", collegeId);
        String stu2Token = loginWithUser("srstu2_" + tag, "STUDENT", collegeId);
        String principalToken = loginWithUser("srprin_" + tag, "PRINCIPAL", collegeId);

        // Student 1 submits sensitive grievance
        MvcResult srRes = mockMvc.perform(post("/api/v1/service-requests")
                        .header("Authorization", "Bearer " + stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "category", "ANTI_RAGGING",
                                "subject", "Confidential grievance " + tag,
                                "description", "Sensitive report details",
                                "sensitive", true,
                                "grievanceType", "ANTI_RAGGING"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sensitive").value(true))
                .andReturn();
        Long srId = objectMapper.readTree(srRes.getResponse().getContentAsString()).get("id").asLong();
        createdRequestIds.add(srId);

        // Unrelated student 2 cannot view -> 403
        mockMvc.perform(get("/api/v1/service-requests/" + srId)
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isForbidden());

        // Principal can view & transition status -> RESOLVED
        mockMvc.perform(get("/api/v1/service-requests/" + srId)
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grievanceType").value("ANTI_RAGGING"));

        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "RESOLVED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Real dashboard summary & permission-aware search & system health
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("COLLEGE"))
                .andExpect(jsonPath("$.departments").isNumber());

        mockMvc.perform(get("/api/v1/search?q=Computer")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departments").isArray());

        mockMvc.perform(get("/api/v1/admin/system/health")
                        .header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.databaseStatus").value("UP"));

        // Student cannot access admin system health -> 403
        mockMvc.perform(get("/api/v1/admin/system/health")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isForbidden());
    }

    private String loginWithUser(String username, String roleCode, Long collegeId) throws Exception {
        User u = new User();
        u.setUsername(username);
        u.setEmail(username + "@kvgce.edu.in");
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
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", "TestPass@123!", "clientType", "API_CLIENT"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
