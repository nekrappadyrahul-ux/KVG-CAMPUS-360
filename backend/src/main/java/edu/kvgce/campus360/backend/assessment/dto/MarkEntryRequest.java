package edu.kvgce.campus360.backend.assessment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record MarkEntryRequest(
        @NotNull Long studentId,
        @DecimalMin("0.00") BigDecimal obtainedMarks,
        boolean absent,
        @Size(max = 255) String remarks
) {}
