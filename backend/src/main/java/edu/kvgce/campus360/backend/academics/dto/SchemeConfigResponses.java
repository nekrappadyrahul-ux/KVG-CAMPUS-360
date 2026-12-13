package edu.kvgce.campus360.backend.academics.dto;

import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import edu.kvgce.campus360.backend.academics.entity.RegulationVerificationStatus;
import edu.kvgce.campus360.backend.academics.entity.VerificationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class SchemeConfigResponses {

    private SchemeConfigResponses() {}

    public record SchemeResponse(Long id, String code, String name, String university, int effectiveFromYear, boolean active) {}

    public record SchemeVersionResponse(
            Long id, Long schemeId, String schemeCode, String versionCode, LocalDate effectiveDate,
            VerificationStatus verificationStatus, String officialSourceReference,
            Integer cieMaxMarks, Integer seeMaxMarks,
            BigDecimal minCiePercent, BigDecimal minSeePercent, BigDecimal minTotalPercent,
            PercentageFormulaType percentageFormulaType, boolean includeFailedInSgpaDenominator,
            Integer firstYearMaxFailedCredits, Integer maxDurationRegularYears,
            Integer maxDurationLateralYears, BigDecimal minAttendancePercent,
            Long approvedBy, LocalDateTime approvedAt) {}

    public record RegulationResponse(
            Long id, Long schemeVersionId, String ruleKey, String ruleValueJson,
            String description, RegulationVerificationStatus verificationStatus, String circularReference) {}

    public record SubjectCreditResponse(
            Long id, Long subjectId, String subjectCode, Long schemeVersionId,
            BigDecimal credits, int lectureHours, int tutorialHours, int practicalHours) {}

    public record GradeScaleResponse(
            Long id, Long schemeVersionId, String gradeLetter,
            BigDecimal minPercent, BigDecimal maxPercent, BigDecimal gradePoint, boolean pass) {}
}
