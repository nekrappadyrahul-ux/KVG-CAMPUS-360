package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.MentorAssignmentType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record MentorAssignRequest(
        @NotNull Long studentId,
        @NotNull Long mentorEmployeeId,
        Long sectionId,
        @NotNull Long academicYearId,
        @NotNull MentorAssignmentType assignmentType,
        @NotNull LocalDate effectiveFrom
) {}
