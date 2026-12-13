package edu.kvgce.campus360.backend.security.dto;

import java.util.List;
import java.util.Set;

public record UserMeResponse(
        Long userId,
        String username,
        String email,
        boolean mustChangePassword,
        Set<String> roles,
        Set<String> permissions,
        List<RoleAssignmentSummary> assignments
) {}
