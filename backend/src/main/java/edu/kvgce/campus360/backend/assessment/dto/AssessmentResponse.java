package edu.kvgce.campus360.backend.assessment.dto;

import edu.kvgce.campus360.backend.assessment.entity.AssessmentLockStatus;
import edu.kvgce.campus360.backend.assessment.entity.AssessmentType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AssessmentResponse(
        Long id,
        Long academicYearId,
        Long semesterId,
        Long sectionId,
        Long subjectId,
        String subjectCode,
        AssessmentType assessmentType,
        String title,
        BigDecimal maxMarks,
        BigDecimal weightagePercent,
        LocalDate assessmentDate,
        AssessmentLockStatus lockStatus,
        Long createdBy
) {}
