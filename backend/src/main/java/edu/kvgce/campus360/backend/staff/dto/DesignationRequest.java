package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.StaffCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DesignationRequest(
        @NotNull Long collegeId,
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 150) String title,
        @NotNull StaffCategory staffCategory,
        @Min(1) int hierarchyRank
) {}
