package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.security.dto.RoleAssignmentSummary;
import edu.kvgce.campus360.backend.security.entity.ScopeType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Server-side authorization evaluator deriving identity and institutional scopes strictly from SecurityContext.
 */
@Component("perm")
public class ScopeSecurityService {

    public boolean has(String permissionCode) {
        AuthenticatedUser user = currentUserOrNull();
        return user != null && user.getPermissionCodes().contains(permissionCode);
    }

    public boolean hasRole(String roleCode) {
        AuthenticatedUser user = currentUserOrNull();
        return user != null && user.getRoleCodes().contains(roleCode);
    }

    public boolean canAccessDepartment(Long departmentId) {
        AuthenticatedUser user = currentUserOrNull();
        if (user == null || departmentId == null) {
            return false;
        }
        for (RoleAssignmentSummary assignment : user.getAssignments()) {
            if (assignment.scopeType() == ScopeType.PLATFORM || assignment.scopeType() == ScopeType.COLLEGE) {
                return true;
            }
            if (assignment.scopeType() == ScopeType.DEPARTMENT && departmentId.equals(assignment.departmentId())) {
                return true;
            }
        }
        return false;
    }

    public boolean canReadCollegeStructure() {
        AuthenticatedUser user = currentUserOrNull();
        if (user == null) {
            return false;
        }
        if (has("PLATFORM_MANAGE") || has("COLLEGE_MANAGE") || has("DEPARTMENT_MANAGE_ALL")) {
            return true;
        }
        return user.getAssignments().stream()
                .anyMatch(a -> a.scopeType() == ScopeType.PLATFORM || a.scopeType() == ScopeType.COLLEGE);
    }

    public boolean canManageDepartment(Long departmentId) {
        if (has("DEPARTMENT_MANAGE_ALL")) {
            return true;
        }
        return has("DEPARTMENT_MANAGE_OWN") && canAccessDepartment(departmentId);
    }

    public AuthenticatedUser requireCurrentUser() {
        AuthenticatedUser user = currentUserOrNull();
        if (user == null) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }
        return user;
    }

    private AuthenticatedUser currentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        return null;
    }
}
