package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StaffStatusChangeRequest(
        @NotNull EmploymentStatus status,
        @NotBlank @Size(max = 500) String reason
) {}
