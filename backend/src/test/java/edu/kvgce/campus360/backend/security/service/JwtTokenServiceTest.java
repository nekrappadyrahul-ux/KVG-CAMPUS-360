package edu.kvgce.campus360.backend.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.kvgce.campus360.backend.config.SecurityProperties;
import edu.kvgce.campus360.backend.security.dto.RoleAssignmentSummary;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.ScopeType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class JwtTokenServiceTest {

    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties();
        String secret = Base64.getEncoder().encodeToString(
                "kvg-campus-360-unit-test-secret-key-at-least-64-bytes-long-0123456789".getBytes(StandardCharsets.UTF_8));
        props.getJwt().setSecret(secret);
        props.getJwt().setAccessExpirationMs(60_000L);
        jwtTokenService = new JwtTokenService(props);
    }

    @Test
    void generateAndValidateTokenPreservesClaims() {
        AuthenticatedUser user = new AuthenticatedUser(
                42L,
                "hod.cse",
                "hod.cse@kvgce.edu.in",
                "hash",
                AccountStatus.ACTIVE,
                false,
                true,
                Set.of("HOD"),
                Set.of("DEPARTMENT_MANAGE_OWN"),
                List.of(new RoleAssignmentSummary("HOD", "Head of Department", ScopeType.DEPARTMENT, 1L, 10L, null)),
                List.of(new SimpleGrantedAuthority("ROLE_HOD"), new SimpleGrantedAuthority("DEPARTMENT_MANAGE_OWN"))
        );

        String token = jwtTokenService.generateAccessToken(user, "sid-123");
        Claims claims = jwtTokenService.parseAndValidate(token);

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get("username", String.class)).isEqualTo("hod.cse");
        assertThat(claims.get("sid", String.class)).isEqualTo("sid-123");
        assertThat(claims.get("mcp", Boolean.class)).isFalse();
    }

    @Test
    void tamperedTokenIsRejected() {
        AuthenticatedUser user = new AuthenticatedUser(
                1L, "admin", "admin@kvgce.edu.in", "hash",
                AccountStatus.ACTIVE, false, true,
                Set.of("SUPER_ADMIN"), Set.of("PLATFORM_MANAGE"), List.of(), List.of()
        );
        String token = jwtTokenService.generateAccessToken(user, "sid-1");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThatThrownBy(() -> jwtTokenService.parseAndValidate(tampered))
                .isInstanceOf(JwtException.class);
    }
}
