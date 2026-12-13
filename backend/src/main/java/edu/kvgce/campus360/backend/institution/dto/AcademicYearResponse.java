package edu.kvgce.campus360.backend.institution.dto;

import java.time.LocalDate;

public record AcademicYearResponse(
        Long id,
        Long collegeId,
        String yearLabel,
        LocalDate startDate,
        LocalDate endDate,
        boolean current
) {}
