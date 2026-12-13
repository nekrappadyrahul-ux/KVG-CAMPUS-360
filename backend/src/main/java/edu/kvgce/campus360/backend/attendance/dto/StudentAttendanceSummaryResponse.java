package edu.kvgce.campus360.backend.attendance.dto;

import java.math.BigDecimal;
import java.util.List;

public record StudentAttendanceSummaryResponse(
        Long studentId,
        String studentName,
        String usn,
        BigDecimal totalConductedHours,
        BigDecimal totalAttendedHours,
        BigDecimal overallPercentage,
        boolean lowAttendanceAlert,
        BigDecimal thresholdPercent,
        List<SubjectAttendanceBreakdown> subjects
) {
    public record SubjectAttendanceBreakdown(
            Long subjectId,
            String subjectCode,
            String subjectName,
            BigDecimal conductedHours,
            BigDecimal attendedHours,
            BigDecimal percentage,
            boolean belowThreshold
    ) {}
}
