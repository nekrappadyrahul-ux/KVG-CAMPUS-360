package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.HodApprovalStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record HodAppointmentResponse(
        Long id,
        Long departmentId,
        String departmentCode,
        Long employeeId,
        String employeeCode,
        String employeeName,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        boolean active,
        HodApprovalStatus approvalStatus,
        Long approvedBy,
        LocalDateTime approvedAt,
        String remarks
) {}
