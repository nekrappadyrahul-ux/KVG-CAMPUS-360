package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.attendance.entity.CalendarEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CalendarEventRequest(
        @NotNull Long collegeId,
        @NotNull Long academicYearId,
        @NotNull LocalDate eventDate,
        @NotBlank @Size(max = 200) String title,
        @NotNull CalendarEventType eventType,
        @Size(max = 500) String description
) {}
