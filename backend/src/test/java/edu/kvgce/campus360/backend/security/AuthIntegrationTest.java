package edu.kvgce.campus360.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kvgce.campus360.backend.audit.repository.AuditLogRepository;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.LoginSessionRepository;
import edu.kvgce.campus360.backend.security.repository.RefreshTokenRepository;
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
class AuthIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private LoginSessionRepository loginSessionRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanupTestUsers() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
        createdUserIds.clear();
    }

    @Test
    void loginRefreshReplayDetectionAndRbacEnforcementWorkEndToEnd() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = createUserWithRole("it_admin_" + suffix, "StrongPass#2026!", "SUPER_ADMIN");
        User student = createUserWithRole("it_student_" + suffix, "StrongPass#2026!", "STUDENT");

        // 1. Unauthenticated access rejected with 401
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        // 2. Student logs in and cannot access AUDIT_READ endpoint (403)
        MvcResult studentLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", student.getUsername(),
                                "password", "StrongPass#2026!",
                                "clientType", "WEB_VAADIN"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roles[0]").value("STUDENT"))
                .andReturn();

        JsonNode studentJson = objectMapper.readTree(studentLogin.getResponse().getContentAsString());
        String studentAccess = studentJson.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + studentAccess))
                .andExpect(status().isForbidden());

        // 3. Super Admin logs in, reads audit logs (200), rotates refresh token, and replay revokes family
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", admin.getUsername(),
                                "password", "StrongPass#2026!",
                                "clientType", "DESKTOP_JAVAFX"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode adminJson = objectMapper.readTree(adminLogin.getResponse().getContentAsString());
        String adminAccess = adminJson.get("accessToken").asText();
        String firstRefresh = adminJson.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isOk());

        // Rotate refresh token
        MvcResult rotatedResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", firstRefresh))))
                .andExpect(status().isOk())
                .andReturn();

        String secondRefresh = objectMapper.readTree(rotatedResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertThat(secondRefresh).isNotEqualTo(firstRefresh);

        // Replaying already-rotated firstRefresh triggers family revocation
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", firstRefresh))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("REFRESH_TOKEN_REVOKED"));

        // Second refresh token in the same family is now also revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", secondRefresh))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("REFRESH_TOKEN_REVOKED"));
    }

    @Test
    void accountLocksAfterFiveFailedAttempts() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = createUserWithRole("it_lock_" + suffix, "ValidPass#2026!", "FACULTY");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "identifier", user.getUsername(),
                                    "password", "WrongPassword",
                                    "clientType", "API_CLIENT"
                            ))))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt even with valid password returns 423 Locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", user.getUsername(),
                                "password", "ValidPass#2026!",
                                "clientType", "API_CLIENT"
                        ))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));
    }

    @Test
    void changePasswordRevokesOldRefreshTokensAndLogoutClosesSession() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = createUserWithRole("it_cpw_" + suffix, "InitialPass#2026!", "HOD");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", user.getEmail(),
                                "password", "InitialPass#2026!",
                                "clientType", "WEB_VAADIN"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        String oldRefreshToken = loginJson.get("refreshToken").asText();
        String sessionTokenId = loginJson.get("sessionTokenId").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(user.getUsername()));

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "InitialPass#2026!",
                                "newPassword", "RotatedPass#2026!"
                        ))))
                .andExpect(status().isNoContent());

        // Old refresh token was revoked during password change
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefreshToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("REFRESH_TOKEN_REVOKED"));

        // Login with new password succeeds, then logout revokes the new refresh token
        MvcResult relogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", user.getUsername(),
                                "password", "RotatedPass#2026!",
                                "clientType", "WEB_VAADIN"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode reloginJson = objectMapper.readTree(relogin.getResponse().getContentAsString());
        String newAccess = reloginJson.get("accessToken").asText();
        String newRefresh = reloginJson.get("refreshToken").asText();
        String newSession = reloginJson.get("sessionTokenId").asText();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + newAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "refreshToken", newRefresh,
                                "sessionTokenId", newSession
                        ))))
                .andExpect(status().isNoContent());

        assertThat(loginSessionRepository.findBySessionTokenId(newSession))
                .isPresent()
                .get()
                .satisfies(s -> assertThat(s.getEndedAt()).isNotNull());
        assertThat(sessionTokenId).isNotBlank();
    }

    private User createUserWithRole(String username, String rawPassword, String roleCode) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Missing seeded role " + roleCode));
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
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);
        return saved;
    }
}
