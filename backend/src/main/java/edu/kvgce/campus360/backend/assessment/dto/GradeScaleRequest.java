package edu.kvgce.campus360.backend.assessment.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record GradeScaleRequest(
        @NotNull Long schemeVersionId,
        @NotBlank @Size(max = 8) String gradeLetter,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal minPercent,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal maxPercent,
        @NotNull @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal gradePoint,
        boolean pass
) {}
