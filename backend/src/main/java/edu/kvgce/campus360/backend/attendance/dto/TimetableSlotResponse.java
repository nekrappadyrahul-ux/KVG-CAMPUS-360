package edu.kvgce.campus360.backend.attendance.dto;

import edu.kvgce.campus360.backend.attendance.entity.SlotType;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableSlotResponse(
        Long id,
        Long academicYearId,
        Long semesterId,
        Long sectionId,
        String sectionCode,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyEmployeeId,
        String facultyName,
        Long classroomId,
        String roomCode,
        Long laboratoryId,
        String labCode,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        SlotType slotType
) {}
