package edu.kvgce.campus360.backend.security.service;

import static org.assertj.core.api.Assertions.assertThat;

import edu.kvgce.campus360.backend.security.dto.RoleAssignmentSummary;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.ScopeType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class ScopeSecurityServiceTest {

    private final ScopeSecurityService scopeSecurityService = new ScopeSecurityService();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void hodCanOnlyAccessOwnDepartment() {
        AuthenticatedUser hod = new AuthenticatedUser(
                7L, "hod.cse", "hod@kvgce.edu.in", "hash",
                AccountStatus.ACTIVE, false, true,
                Set.of("HOD"),
                Set.of("DEPARTMENT_MANAGE_OWN"),
                List.of(new RoleAssignmentSummary("HOD", "Head of Department", ScopeType.DEPARTMENT, 1L, 101L, null)),
                List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(hod, null, hod.getAuthorities()));

        assertThat(scopeSecurityService.has("DEPARTMENT_MANAGE_OWN")).isTrue();
        assertThat(scopeSecurityService.has("PLATFORM_MANAGE")).isFalse();
        assertThat(scopeSecurityService.canAccessDepartment(101L)).isTrue();
        assertThat(scopeSecurityService.canAccessDepartment(202L)).isFalse();
    }

    @Test
    void principalHasCollegeWideDepartmentReadScope() {
        AuthenticatedUser principal = new AuthenticatedUser(
                2L, "principal", "principal@kvgce.edu.in", "hash",
                AccountStatus.ACTIVE, false, true,
                Set.of("PRINCIPAL"),
                Set.of("AUDIT_READ"),
                List.of(new RoleAssignmentSummary("PRINCIPAL", "Principal", ScopeType.COLLEGE, 1L, null, null)),
                List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        assertThat(scopeSecurityService.canAccessDepartment(101L)).isTrue();
        assertThat(scopeSecurityService.canAccessDepartment(202L)).isTrue();
    }
}
