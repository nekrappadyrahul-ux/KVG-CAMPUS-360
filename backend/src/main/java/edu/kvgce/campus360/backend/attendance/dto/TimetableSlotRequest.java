package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.attendance.entity.SlotType;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableSlotRequest(
        @NotNull Long academicYearId,
        @NotNull Long semesterId,
        @NotNull Long sectionId,
        @NotNull Long subjectId,
        @NotNull Long facultyEmployeeId,
        Long classroomId,
        Long laboratoryId,
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull SlotType slotType
) {}
