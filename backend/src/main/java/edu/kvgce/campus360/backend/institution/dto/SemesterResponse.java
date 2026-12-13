package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.SemesterStatus;
import edu.kvgce.campus360.backend.institution.entity.TermType;
import java.time.LocalDate;

public record SemesterResponse(
        Long id,
        Long academicYearId,
        String academicYearLabel,
        Long programmeId,
        String programmeCode,
        int semesterNumber,
        TermType termType,
        LocalDate startDate,
        LocalDate endDate,
        SemesterStatus status
) {}
