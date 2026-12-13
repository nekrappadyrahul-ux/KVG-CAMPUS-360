package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.DepartmentType;
import java.time.LocalDateTime;

public record DepartmentResponse(
        Long id,
        Long collegeId,
        String code,
        String name,
        DepartmentType departmentType,
        boolean active,
        LocalDateTime archivedAt
) {}
