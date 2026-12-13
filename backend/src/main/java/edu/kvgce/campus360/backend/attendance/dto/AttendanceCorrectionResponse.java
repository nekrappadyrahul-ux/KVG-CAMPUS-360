package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.staff.entity.ApprovalStatus;
import java.time.LocalDateTime;

public record AttendanceCorrectionResponse(
        Long id,
        Long attendanceRecordId,
        Long studentId,
        String oldStatus,
        String newStatus,
        String reason,
        ApprovalStatus status,
        LocalDateTime requestedAt
) {}
