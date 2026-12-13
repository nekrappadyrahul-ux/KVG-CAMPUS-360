package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.StudentStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record StudentPromoteRequest(
        @Min(1) Integer newSemester,
        Long newSectionId,
        Long newDepartmentId,
        StudentStatus newStatus,
        @Size(max = 500) String reason
) {}
