package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SectionRequest(
        @NotNull Long departmentId,
        @NotNull Long programmeId,
        @NotNull Long academicYearId,
        @Min(1) int semesterNumber,
        @NotBlank @Size(max = 16) String sectionCode,
        @Size(max = 32) String batchLabel
) {}
