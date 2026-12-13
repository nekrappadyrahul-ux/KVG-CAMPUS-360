package edu.kvgce.campus360.backend.assessment.dto;

import edu.kvgce.campus360.backend.assessment.entity.AssessmentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AssessmentRequest(
        @NotNull Long academicYearId,
        @NotNull Long semesterId,
        @NotNull Long sectionId,
        @NotNull Long subjectId,
        @NotNull AssessmentType assessmentType,
        @NotBlank @Size(max = 150) String title,
        @NotNull @DecimalMin("0.01") BigDecimal maxMarks,
        BigDecimal weightagePercent,
        LocalDate assessmentDate
) {}
