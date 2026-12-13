package edu.kvgce.campus360.backend.academics.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubjectRequest(
        @NotNull Long courseId,
        @NotNull Long programmeId,
        @Min(1) int semesterNumber,
        @NotBlank @Size(max = 40) String subjectCode,
        @NotBlank @Size(max = 255) String subjectName,
        @Min(0) int cieMax,
        @Min(0) int seeMax,
        boolean zeroCredit
) {}
