package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.attendance.entity.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceCorrectionRequest(
        @NotNull Long attendanceRecordId,
        @NotNull AttendanceStatus newStatus,
        @NotBlank @Size(max = 500) String reason
) {}
