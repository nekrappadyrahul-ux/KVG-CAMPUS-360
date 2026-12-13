package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.ProgrammeLevel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProgrammeRequest(
        @NotNull Long collegeId,
        @NotNull Long departmentId,
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 200) String name,
        @NotNull ProgrammeLevel level,
        @Min(1) int durationYears,
        @Min(1) int totalSemesters,
        @Min(1) Integer intakeCapacity
) {}
