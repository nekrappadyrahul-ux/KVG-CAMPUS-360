package edu.kvgce.campus360.backend.academics.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SubjectCreditRequest(
        @NotNull Long subjectId,
        @NotNull Long schemeVersionId,
        @NotNull @DecimalMin("0.00") BigDecimal credits,
        @Min(0) int lectureHours,
        @Min(0) int tutorialHours,
        @Min(0) int practicalHours
) {}
