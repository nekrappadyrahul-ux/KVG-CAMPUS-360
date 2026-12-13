package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AcademicYearRequest(
        @NotNull Long collegeId,
        @NotBlank @Size(max = 20) String yearLabel,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        boolean current
) {}
