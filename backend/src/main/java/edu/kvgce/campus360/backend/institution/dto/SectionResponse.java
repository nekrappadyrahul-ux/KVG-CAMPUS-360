package edu.kvgce.campus360.backend.institution.dto;

public record SectionResponse(
        Long id,
        Long departmentId,
        String departmentCode,
        Long programmeId,
        String programmeCode,
        Long academicYearId,
        String academicYearLabel,
        int semesterNumber,
        String sectionCode,
        String batchLabel,
        boolean active
) {}
