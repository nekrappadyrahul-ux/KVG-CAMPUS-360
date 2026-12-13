package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.ApprovalStatus;
import edu.kvgce.campus360.backend.staff.entity.TransferType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record StaffTransferRequest(
        @NotNull TransferType transferType,
        Long toDepartmentId,
        Long toOfficeId,
        Long toDesignationId,
        @NotNull LocalDate effectiveDate,
        @Size(max = 500) String reason
) {}
