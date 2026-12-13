package edu.kvgce.campus360.backend.vtuengine.dto;

import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import edu.kvgce.campus360.backend.assessment.entity.ProgressionStatus;
import edu.kvgce.campus360.backend.assessment.entity.ResultStatus;
import edu.kvgce.campus360.backend.vtuengine.entity.FailureReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public final class VtuEngineDtos {

    private VtuEngineDtos() {}

    public record RecordSubjectGradeRequest(
            @NotNull Long studentId,
            @NotNull Long semesterId,
            @NotNull Long subjectId,
            @NotNull Long schemeVersionId,
            @DecimalMin("0.00") BigDecimal cieMarks,
            @DecimalMin("0.00") BigDecimal seeMarks,
            ResultStatus explicitStatus,
            FailureReason explicitFailureReason,
            boolean publishNow
    ) {}

    public record GradeResponse(
            Long id, Long studentId, Long semesterId, Long subjectId, String subjectCode,
            String subjectName, Long schemeVersionId, BigDecimal cieMarks, BigDecimal seeMarks,
            BigDecimal totalMarks, String gradeLetter, BigDecimal gradePoint, BigDecimal credits,
            ResultStatus resultStatus, int attemptNumber
    ) {}

    public record SubjectBreakdownItem(
            String subjectCode, String subjectName, BigDecimal credits, boolean zeroCredit,
            BigDecimal totalMarks, String gradeLetter, BigDecimal gradePoint,
            BigDecimal creditPoints, ResultStatus status, boolean includedInSgpaDenominator
    ) {}

    public record SgpaCalculationResponse(
            Long studentId, Long semesterId, Long schemeVersionId, int resultVersion,
            BigDecimal creditPointsSum, BigDecimal applicableCreditsSum,
            BigDecimal creditsEarned, BigDecimal sgpa, boolean schemeVerified,
            List<SubjectBreakdownItem> breakdown
    ) {}

    public record CgpaProgressionResponse(
            Long studentId, Long upToSemesterId, Long schemeVersionId,
            BigDecimal cgpa, BigDecimal percentage, PercentageFormulaType formulaUsed,
            String degreeClassification, ProgressionStatus progressionStatus,
            String progressionExplanation, BigDecimal activeBacklogCredits,
            int activeBacklogCount, boolean schemeVerified, List<String> requiredActions
    ) {}

    public record BacklogItemResponse(
            Long id, Long studentId, Long semesterId, int semesterNumber,
            Long subjectId, String subjectCode, String subjectName,
            FailureReason failureReason, String statusCode, boolean cleared,
            int attemptsCount
    ) {}

    public record SimulatorSubjectInput(
            @NotBlank String subjectCode,
            @NotNull @DecimalMin("0.00") @DecimalMax("20.00") BigDecimal credits,
            boolean zeroCredit,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal totalMarks,
            boolean passed
    ) {}

    public record SimulatorCalculationRequest(
            @NotNull Long schemeVersionId,
            @NotEmpty @Valid List<SimulatorSubjectInput> subjects
    ) {}
}
