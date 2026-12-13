package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.MentorAssignmentType;
import java.time.LocalDate;

public record MentorAssignmentResponse(
        Long id,
        Long studentId,
        String studentName,
        String studentUsn,
        Long mentorEmployeeId,
        String mentorName,
        Long sectionId,
        Long academicYearId,
        MentorAssignmentType assignmentType,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        boolean active
) {}
