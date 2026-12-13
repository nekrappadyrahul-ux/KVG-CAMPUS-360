package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.ProgrammeLevel;

public record ProgrammeResponse(
        Long id,
        Long collegeId,
        Long departmentId,
        String departmentCode,
        String code,
        String name,
        ProgrammeLevel level,
        int durationYears,
        int totalSemesters,
        Integer intakeCapacity,
        boolean active
) {}
