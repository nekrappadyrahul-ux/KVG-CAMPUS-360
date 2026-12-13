package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.SemesterStatus;
import edu.kvgce.campus360.backend.institution.entity.TermType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record SemesterRequest(
        @NotNull Long academicYearId,
        @NotNull Long programmeId,
        @Min(1) int semesterNumber,
        @NotNull TermType termType,
        LocalDate startDate,
        LocalDate endDate,
        SemesterStatus status
) {}
