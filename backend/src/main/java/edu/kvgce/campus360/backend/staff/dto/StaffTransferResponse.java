package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.ApprovalStatus;
import edu.kvgce.campus360.backend.staff.entity.TransferType;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record StaffTransferResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        Long fromDepartmentId,
        Long toDepartmentId,
        Long fromOfficeId,
        Long toOfficeId,
        TransferType transferType,
        LocalDate effectiveDate,
        String reason,
        ApprovalStatus approvalStatus,
        Long approvedBy,
        LocalDateTime approvedAt
) {}
