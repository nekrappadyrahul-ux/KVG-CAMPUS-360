package edu.kvgce.campus360.backend.staff.dto;

import java.time.LocalDate;

public record EmploymentRecordResponse(
        Long id,
        Long employeeId,
        String designationTitle,
        String departmentCode,
        String officeName,
        String employmentStatus,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        String remarks
) {}
