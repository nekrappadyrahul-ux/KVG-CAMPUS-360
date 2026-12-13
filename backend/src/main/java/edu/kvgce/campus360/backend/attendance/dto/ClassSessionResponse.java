package edu.kvgce.campus360.backend.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record ClassSessionResponse(
        Long id,
        Long subjectId,
        String subjectCode,
        Long sectionId,
        String sectionCode,
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        BigDecimal hoursCount,
        int markedStudentsCount
) {}
