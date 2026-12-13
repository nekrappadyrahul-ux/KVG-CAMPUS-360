package edu.kvgce.campus360.backend.academics.dto;

import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SchemeVersionRequest(
        @NotNull Long schemeId,
        @NotBlank @Size(max = 40) String versionCode,
        @NotNull LocalDate effectiveDate,
        @Size(max = 500) String officialSourceReference,
        @Size(max = 500) String sourceDocumentPath,
        Integer cieMaxMarks,
        Integer seeMaxMarks,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal minCiePercent,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal minSeePercent,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal minTotalPercent,
        PercentageFormulaType percentageFormulaType,
        Boolean includeFailedInSgpaDenominator,
        Integer firstYearMaxFailedCredits,
        Integer maxDurationRegularYears,
        Integer maxDurationLateralYears,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal minAttendancePercent
) {}
