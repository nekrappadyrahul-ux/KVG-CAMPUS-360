package edu.kvgce.campus360.backend.security.dto;

import edu.kvgce.campus360.backend.security.entity.ScopeType;

public record RoleAssignmentSummary(
        String roleCode,
        String roleName,
        ScopeType scopeType,
        Long collegeId,
        Long departmentId,
        Long officeId
) {}
