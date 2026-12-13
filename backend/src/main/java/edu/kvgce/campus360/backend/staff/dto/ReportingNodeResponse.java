package edu.kvgce.campus360.backend.staff.dto;

import java.util.List;

public record ReportingNodeResponse(
        Long employeeId,
        String employeeCode,
        String fullName,
        String designationTitle,
        String departmentCode,
        List<ReportingNodeResponse> directReports
) {}
