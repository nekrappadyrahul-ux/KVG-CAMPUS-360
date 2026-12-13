package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.attendance.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record MarkSessionAttendanceRequest(
        @NotNull Long academicYearId,
        @NotNull Long semesterId,
        @NotNull Long sectionId,
        @NotNull Long subjectId,
        Long classroomId,
        @NotNull LocalDate sessionDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @DecimalMin("0.5") BigDecimal hoursCount,
        @Size(max = 500) String topicCovered,
        @NotEmpty @Valid List<StudentMarkEntry> entries
) {
    public record StudentMarkEntry(
            @NotNull Long studentId,
            @NotNull AttendanceStatus status
    ) {}
}
