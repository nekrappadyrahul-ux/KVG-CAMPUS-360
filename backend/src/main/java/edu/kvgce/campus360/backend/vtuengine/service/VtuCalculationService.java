package edu.kvgce.campus360.backend.vtuengine.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.entity.SubjectCredit;
import edu.kvgce.campus360.backend.academics.entity.VerificationStatus;
import edu.kvgce.campus360.backend.academics.repository.SchemeVersionRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectCreditRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.assessment.entity.CgpaRecord;
import edu.kvgce.campus360.backend.assessment.entity.Grade;
import edu.kvgce.campus360.backend.assessment.entity.GradeScale;
import edu.kvgce.campus360.backend.assessment.entity.ProgressionStatus;
import edu.kvgce.campus360.backend.assessment.entity.Result;
import edu.kvgce.campus360.backend.assessment.entity.ResultStatus;
import edu.kvgce.campus360.backend.assessment.entity.SgpaRecord;
import edu.kvgce.campus360.backend.assessment.repository.CgpaRecordRepository;
import edu.kvgce.campus360.backend.assessment.repository.GradeRepository;
import edu.kvgce.campus360.backend.assessment.repository.GradeScaleRepository;
import edu.kvgce.campus360.backend.assessment.repository.ResultRepository;
import edu.kvgce.campus360.backend.assessment.repository.SgpaRecordRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.service.StudentService;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.BacklogItemResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.CgpaProgressionResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.GradeResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.RecordSubjectGradeRequest;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SgpaCalculationResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SimulatorCalculationRequest;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SimulatorSubjectInput;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SubjectBreakdownItem;
import edu.kvgce.campus360.backend.vtuengine.entity.BacklogRecord;
import edu.kvgce.campus360.backend.vtuengine.entity.FailureReason;
import edu.kvgce.campus360.backend.vtuengine.repository.BacklogRecordRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VtuCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final StudentService studentService;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final SchemeVersionRepository schemeVersionRepository;
    private final SubjectCreditRepository subjectCreditRepository;
    private final GradeScaleRepository gradeScaleRepository;
    private final GradeRepository gradeRepository;
    private final SgpaRecordRepository sgpaRecordRepository;
    private final CgpaRecordRepository cgpaRecordRepository;
    private final ResultRepository resultRepository;
    private final BacklogRecordRepository backlogRecordRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public VtuCalculationService(
            StudentService studentService,
            SemesterRepository semesterRepository,
            SubjectRepository subjectRepository,
            SchemeVersionRepository schemeVersionRepository,
            SubjectCreditRepository subjectCreditRepository,
            GradeScaleRepository gradeScaleRepository,
            GradeRepository gradeRepository,
            SgpaRecordRepository sgpaRecordRepository,
            CgpaRecordRepository cgpaRecordRepository,
            ResultRepository resultRepository,
            BacklogRecordRepository backlogRecordRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.studentService = studentService;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.schemeVersionRepository = schemeVersionRepository;
        this.subjectCreditRepository = subjectCreditRepository;
        this.gradeScaleRepository = gradeScaleRepository;
        this.gradeRepository = gradeRepository;
        this.sgpaRecordRepository = sgpaRecordRepository;
        this.cgpaRecordRepository = cgpaRecordRepository;
        this.resultRepository = resultRepository;
        this.backlogRecordRepository = backlogRecordRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public GradeResponse recordSubjectGrade(RecordSubjectGradeRequest req) {
        Student student = studentService.requireStudent(req.studentId());
        Semester semester = requireSemester(req.semesterId());
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND",
                        "Subject not found: " + req.subjectId()));
        SchemeVersion sv = requireSchemeVersion(req.schemeVersionId());

        BigDecimal credits = subject.isZeroCredit()
                ? BigDecimal.ZERO
                : subjectCreditRepository.findBySubjectIdAndSchemeVersionId(subject.getId(), sv.getId())
                        .map(SubjectCredit::getCredits)
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "SUBJECT_CREDITS_NOT_CONFIGURED",
                                "Credits not configured for subject " + subject.getSubjectCode()
                                        + " under scheme version " + sv.getVersionCode()));

        BigDecimal cie = req.cieMarks() != null ? req.cieMarks() : BigDecimal.ZERO;
        BigDecimal see = req.seeMarks() != null ? req.seeMarks() : BigDecimal.ZERO;
        BigDecimal total = cie.add(see);
        int maxTotal = Math.max(1, subject.getCieMax() + subject.getSeeMax());
        BigDecimal totalPercent = total.multiply(HUNDRED)
                .divide(BigDecimal.valueOf(maxTotal), 2, RoundingMode.HALF_UP);

        ResultStatus status = evaluateResultStatus(req.explicitStatus(), cie, see, totalPercent, subject, sv);
        GradeScale matchedScale = resolveGradeScale(sv.getId(), totalPercent, status);

        int nextAttempt = gradeRepository
                .findTopByStudentIdAndSemesterIdAndSubjectIdOrderByAttemptNumberDesc(
                        student.getId(), semester.getId(), subject.getId())
                .map(g -> g.getAttemptNumber() + 1)
                .orElse(1);

        Grade grade = new Grade();
        grade.setStudent(student);
        grade.setSemester(semester);
        grade.setSubject(subject);
        grade.setSchemeVersion(sv);
        grade.setCieMarks(cie);
        grade.setSeeMarks(see);
        grade.setTotalMarks(total);
        grade.setGradeLetter(matchedScale.getGradeLetter());
        grade.setGradePoint(status == ResultStatus.PASS ? matchedScale.getGradePoint() : BigDecimal.ZERO);
        grade.setCredits(credits);
        grade.setResultStatus(status);
        grade.setAttemptNumber(nextAttempt);
        if (req.publishNow()) {
            grade.setPublishedAt(LocalDateTime.now());
        }
        Grade saved = gradeRepository.save(grade);

        syncBacklogRecord(student, semester, subject, status, req.explicitFailureReason(), nextAttempt);

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), "GRADE_RECORDED",
                "grades", saved.getId().toString(), null,
                "\"" + saved.getGradeLetter() + ":" + saved.getResultStatus().name() + "\"",
                "Attempt " + nextAttempt + " for " + subject.getSubjectCode(), "APPROVED",
                actor.getUserId(), null, null);

        return toGradeResponse(saved);
    }

    @Transactional
    public SgpaCalculationResponse calculateAndPersistSemesterResult(
            Long studentId, Long semesterId, Long schemeVersionId, boolean publish) {
        Student student = studentService.requireStudent(studentId);
        Semester semester = requireSemester(semesterId);
        SchemeVersion sv = requireSchemeVersion(schemeVersionId);

        List<Grade> allGrades = gradeRepository
                .findByStudentIdAndSemesterIdOrderBySubjectIdAscAttemptNumberDesc(studentId, semesterId);
        if (allGrades.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_GRADES_FOR_SEMESTER",
                    "No grades recorded for student " + studentId + " in semester " + semesterId);
        }

        // Latest attempt per subject
        Map<Long, Grade> latestBySubject = new LinkedHashMap<>();
        for (Grade g : allGrades) {
            latestBySubject.putIfAbsent(g.getSubject().getId(), g);
        }

        List<SubjectBreakdownItem> breakdown = new ArrayList<>();
        BigDecimal creditPointsSum = BigDecimal.ZERO;
        BigDecimal applicableCreditsSum = BigDecimal.ZERO;
        BigDecimal creditsEarned = BigDecimal.ZERO;
        BigDecimal creditsRegistered = BigDecimal.ZERO;

        for (Grade g : latestBySubject.values()) {
            boolean zeroCredit = g.getSubject().isZeroCredit() || g.getCredits().compareTo(BigDecimal.ZERO) == 0;
            boolean passed = g.getResultStatus() == ResultStatus.PASS;
            if (!zeroCredit) {
                creditsRegistered = creditsRegistered.add(g.getCredits());
            }
            if (!zeroCredit && passed) {
                creditsEarned = creditsEarned.add(g.getCredits());
            }
            boolean includeInDenom = !zeroCredit && (passed || sv.isIncludeFailedInSgpaDenominator());
            BigDecimal cp = includeInDenom ? g.getCredits().multiply(g.getGradePoint()) : BigDecimal.ZERO;
            if (includeInDenom) {
                creditPointsSum = creditPointsSum.add(cp);
                applicableCreditsSum = applicableCreditsSum.add(g.getCredits());
            }
            breakdown.add(new SubjectBreakdownItem(
                    g.getSubject().getSubjectCode(),
                    g.getSubject().getSubjectName(),
                    g.getCredits(),
                    zeroCredit,
                    g.getTotalMarks(),
                    g.getGradeLetter(),
                    g.getGradePoint(),
                    cp.setScale(2, RoundingMode.HALF_UP),
                    g.getResultStatus(),
                    includeInDenom
            ));
        }

        BigDecimal sgpa = applicableCreditsSum.compareTo(BigDecimal.ZERO) > 0
                ? creditPointsSum.divide(applicableCreditsSum, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        SgpaRecord sgpaRec = new SgpaRecord();
        sgpaRec.setStudent(student);
        sgpaRec.setSemester(semester);
        sgpaRec.setSchemeVersion(sv);
        sgpaRec.setSgpa(sgpa);
        sgpaRec.setCreditPointsSum(creditPointsSum.setScale(2, RoundingMode.HALF_UP));
        sgpaRec.setApplicableCreditsSum(applicableCreditsSum.setScale(2, RoundingMode.HALF_UP));
        sgpaRecordRepository.save(sgpaRec);

        int nextResultVer = resultRepository
                .findTopByStudentIdAndSemesterIdOrderByResultVersionDesc(studentId, semesterId)
                .map(r -> r.getResultVersion() + 1)
                .orElse(1);

        Result res = new Result();
        res.setStudent(student);
        res.setSemester(semester);
        res.setSchemeVersion(sv);
        res.setResultVersion(nextResultVer);
        res.setTotalCreditsRegistered(creditsRegistered.setScale(2, RoundingMode.HALF_UP));
        res.setTotalCreditsEarned(creditsEarned.setScale(2, RoundingMode.HALF_UP));
        res.setSgpa(sgpa);
        res.setCalculationBreakdownJson(toJson(breakdown));
        res.setPublished(publish);
        if (publish) {
            AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
            res.setPublishedAt(LocalDateTime.now());
            res.setPublishedBy(actor.getUserId());
        }
        resultRepository.save(res);

        return new SgpaCalculationResponse(
                studentId, semesterId, sv.getId(), nextResultVer,
                sgpaRec.getCreditPointsSum(), sgpaRec.getApplicableCreditsSum(),
                creditsEarned.setScale(2, RoundingMode.HALF_UP), sgpa,
                sv.getVerificationStatus() == VerificationStatus.VERIFIED, breakdown
        );
    }

    @Transactional
    public CgpaProgressionResponse calculateAndPersistCgpaAndProgression(
            Long studentId, Long upToSemesterId, Long schemeVersionId) {
        Student student = studentService.requireStudent(studentId);
        Semester upToSem = requireSemester(upToSemesterId);
        SchemeVersion sv = requireSchemeVersion(schemeVersionId);

        List<Grade> allGrades = gradeRepository
                .findByStudentIdOrderBySemesterIdAscSubjectIdAscAttemptNumberDesc(studentId);
        if (allGrades.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_GRADES_FOUND",
                    "No grades found for student " + studentId);
        }

        // Latest attempt per subject up to upToSem.semesterNumber (list is ordered by attemptNumber DESC)
        Map<Long, Grade> latestPerSubject = new LinkedHashMap<>();
        for (Grade g : allGrades) {
            if (g.getSemester().getSemesterNumber() <= upToSem.getSemesterNumber()) {
                latestPerSubject.putIfAbsent(g.getSubject().getId(), g);
            }
        }

        BigDecimal cpSum = BigDecimal.ZERO;
        BigDecimal credSum = BigDecimal.ZERO;
        for (Grade g : latestPerSubject.values()) {
            boolean zeroCredit = g.getSubject().isZeroCredit() || g.getCredits().compareTo(BigDecimal.ZERO) == 0;
            if (!zeroCredit && (g.getResultStatus() == ResultStatus.PASS || sv.isIncludeFailedInSgpaDenominator())) {
                cpSum = cpSum.add(g.getCredits().multiply(g.getGradePoint()));
                credSum = credSum.add(g.getCredits());
            }
        }

        BigDecimal cgpa = credSum.compareTo(BigDecimal.ZERO) > 0
                ? cpSum.divide(credSum, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal percentage = convertCgpaToPercentage(cgpa, sv.getPercentageFormulaType());
        String classification = classifyDegree(cgpa, percentage);

        // Evaluate active backlogs & first-year failed credits
        List<BacklogRecord> openBacklogs = backlogRecordRepository.findByStudentIdAndClearedFalse(studentId);
        BigDecimal activeBacklogCredits = BigDecimal.ZERO;
        BigDecimal firstYearBacklogCredits = BigDecimal.ZERO;
        for (BacklogRecord br : openBacklogs) {
            BigDecimal subjCred = subjectCreditRepository
                    .findBySubjectIdAndSchemeVersionId(br.getSubject().getId(), sv.getId())
                    .map(SubjectCredit::getCredits)
                    .orElse(BigDecimal.ZERO);
            activeBacklogCredits = activeBacklogCredits.add(subjCred);
            if (br.getSemester().getSemesterNumber() <= 2) {
                firstYearBacklogCredits = firstYearBacklogCredits.add(subjCred);
            }
        }

        List<String> requiredActions = new ArrayList<>();
        ProgressionStatus progStatus;
        StringBuilder explanation = new StringBuilder();

        if (sv.getVerificationStatus() != VerificationStatus.VERIFIED) {
            progStatus = ProgressionStatus.PENDING_VERIFICATION;
            explanation.append("Scheme version ").append(sv.getVersionCode())
                    .append(" is AWAITING_VERIFICATION against official VTU circulars. ");
            requiredActions.add("Admin/Exam Controller must verify scheme version " + sv.getVersionCode());
        } else if (sv.getFirstYearMaxFailedCredits() != null
                && upToSem.getSemesterNumber() >= 4
                && firstYearBacklogCredits.compareTo(BigDecimal.valueOf(sv.getFirstYearMaxFailedCredits())) > 0) {
            progStatus = ProgressionStatus.NOT_ELIGIBLE;
            explanation.append("First-year active backlog credits (").append(firstYearBacklogCredits)
                    .append(") exceed configured limit (").append(sv.getFirstYearMaxFailedCredits()).append("). ");
            requiredActions.add("Clear first-year backlog credits before vertical progression.");
        } else {
            progStatus = ProgressionStatus.ELIGIBLE;
            explanation.append("Eligible for vertical progression under ").append(sv.getVersionCode()).append(". ");
        }

        for (BacklogRecord br : openBacklogs) {
            requiredActions.add("Clear backlog " + br.getSubject().getSubjectCode()
                    + " (" + br.getStatusCode() + " - " + br.getFailureReason().name() + ")");
        }

        CgpaRecord rec = new CgpaRecord();
        rec.setStudent(student);
        rec.setUpToSemester(upToSem);
        rec.setSchemeVersion(sv);
        rec.setCgpa(cgpa);
        rec.setPercentage(percentage);
        rec.setProgressionStatus(progStatus);
        rec.setProgressionExplanation(explanation.toString().trim());
        cgpaRecordRepository.save(rec);

        return new CgpaProgressionResponse(
                studentId, upToSemesterId, sv.getId(), cgpa, percentage,
                sv.getPercentageFormulaType(), classification, progStatus,
                rec.getProgressionExplanation(), activeBacklogCredits,
                openBacklogs.size(), sv.getVerificationStatus() == VerificationStatus.VERIFIED,
                requiredActions
        );
    }

    @Transactional(readOnly = true)
    public SgpaCalculationResponse simulateCalculation(SimulatorCalculationRequest req) {
        SchemeVersion sv = requireSchemeVersion(req.schemeVersionId());
        List<SubjectBreakdownItem> breakdown = new ArrayList<>();
        BigDecimal cpSum = BigDecimal.ZERO;
        BigDecimal denomSum = BigDecimal.ZERO;
        BigDecimal earnedSum = BigDecimal.ZERO;

        for (SimulatorSubjectInput s : req.subjects()) {
            ResultStatus status = s.passed() ? ResultStatus.PASS : ResultStatus.F;
            GradeScale scale = resolveGradeScale(req.schemeVersionId(), s.totalMarks(), status);
            BigDecimal gp = s.passed() ? scale.getGradePoint() : BigDecimal.ZERO;
            boolean includeInDenom = !s.zeroCredit()
                    && s.credits().compareTo(BigDecimal.ZERO) > 0
                    && (s.passed() || sv.isIncludeFailedInSgpaDenominator());

            BigDecimal cp = includeInDenom ? s.credits().multiply(gp) : BigDecimal.ZERO;
            if (includeInDenom) {
                cpSum = cpSum.add(cp);
                denomSum = denomSum.add(s.credits());
            }
            if (!s.zeroCredit() && s.passed()) {
                earnedSum = earnedSum.add(s.credits());
            }
            breakdown.add(new SubjectBreakdownItem(
                    s.subjectCode(), s.subjectCode(), s.credits(), s.zeroCredit(),
                    s.totalMarks(), scale.getGradeLetter(), gp,
                    cp.setScale(2, RoundingMode.HALF_UP), status, includeInDenom));
        }

        BigDecimal sgpa = denomSum.compareTo(BigDecimal.ZERO) > 0
                ? cpSum.divide(denomSum, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new SgpaCalculationResponse(
                null, null, sv.getId(), 0,
                cpSum.setScale(2, RoundingMode.HALF_UP),
                denomSum.setScale(2, RoundingMode.HALF_UP),
                earnedSum.setScale(2, RoundingMode.HALF_UP),
                sgpa, sv.getVerificationStatus() == VerificationStatus.VERIFIED, breakdown);
    }

    @Transactional(readOnly = true)
    public List<BacklogItemResponse> getStudentBacklogs(Long studentId) {
        Student student = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(student);
        return backlogRecordRepository.findByStudentIdOrderBySemesterIdAscSubjectIdAsc(studentId).stream()
                .map(b -> new BacklogItemResponse(
                        b.getId(), studentId, b.getSemester().getId(), b.getSemester().getSemesterNumber(),
                        b.getSubject().getId(), b.getSubject().getSubjectCode(), b.getSubject().getSubjectName(),
                        b.getFailureReason(), b.getStatusCode(), b.isCleared(), b.getAttemptsCount()))
                .toList();
    }

    public BigDecimal convertCgpaToPercentage(BigDecimal cgpa, PercentageFormulaType formula) {
        return switch (formula) {
            case CGPA_TIMES_10 -> cgpa.multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
            case CGPA_MINUS_0_75_TIMES_10 -> cgpa.subtract(new BigDecimal("0.75"))
                    .max(BigDecimal.ZERO)
                    .multiply(BigDecimal.TEN)
                    .setScale(2, RoundingMode.HALF_UP);
            case CUSTOM -> cgpa.multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
        };
    }

    private String classifyDegree(BigDecimal cgpa, BigDecimal percentage) {
        if (cgpa.compareTo(new BigDecimal("7.75")) >= 0 || percentage.compareTo(new BigDecimal("70.00")) >= 0) {
            return "First Class with Distinction";
        }
        if (cgpa.compareTo(new BigDecimal("6.75")) >= 0 || percentage.compareTo(new BigDecimal("60.00")) >= 0) {
            return "First Class";
        }
        if (percentage.compareTo(new BigDecimal("50.00")) >= 0) {
            return "Second Class";
        }
        return "Pass Class";
    }

    private ResultStatus evaluateResultStatus(
            ResultStatus explicitStatus, BigDecimal cie, BigDecimal see, BigDecimal totalPercent,
            Subject subject, SchemeVersion sv) {
        if (explicitStatus != null) {
            return explicitStatus;
        }
        if (sv.getMinCiePercent() != null && subject.getCieMax() > 0) {
            BigDecimal ciePct = cie.multiply(HUNDRED)
                    .divide(BigDecimal.valueOf(subject.getCieMax()), 2, RoundingMode.HALF_UP);
            if (ciePct.compareTo(sv.getMinCiePercent()) < 0) {
                return ResultStatus.NE;
            }
        }
        if (sv.getMinSeePercent() != null && subject.getSeeMax() > 0) {
            BigDecimal seePct = see.multiply(HUNDRED)
                    .divide(BigDecimal.valueOf(subject.getSeeMax()), 2, RoundingMode.HALF_UP);
            if (seePct.compareTo(sv.getMinSeePercent()) < 0) {
                return ResultStatus.F;
            }
        }
        if (sv.getMinTotalPercent() != null && totalPercent.compareTo(sv.getMinTotalPercent()) < 0) {
            return ResultStatus.F;
        }
        return totalPercent.compareTo(new BigDecimal("40.00")) >= 0 ? ResultStatus.PASS : ResultStatus.F;
    }

    private GradeScale resolveGradeScale(Long schemeVersionId, BigDecimal percent, ResultStatus status) {
        List<GradeScale> scales = gradeScaleRepository.findBySchemeVersionIdOrderByMinPercentDesc(schemeVersionId);
        if (scales.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "GRADE_SCALES_NOT_CONFIGURED",
                    "No grade scales configured for scheme version " + schemeVersionId);
        }
        if (status != ResultStatus.PASS) {
            return scales.stream()
                    .filter(s -> !s.isPass())
                    .findFirst()
                    .orElseGet(() -> scales.get(scales.size() - 1));
        }
        return scales.stream()
                .filter(s -> percent.compareTo(s.getMinPercent()) >= 0 && percent.compareTo(s.getMaxPercent()) <= 0)
                .findFirst()
                .orElseGet(() -> scales.get(scales.size() - 1));
    }

    private void syncBacklogRecord(
            Student student, Semester semester, Subject subject,
            ResultStatus status, FailureReason explicitReason, int attemptNumber) {
        BacklogRecord existing = backlogRecordRepository
                .findByStudentIdAndSubjectIdAndSemesterId(student.getId(), subject.getId(), semester.getId())
                .orElse(null);

        if (status == ResultStatus.PASS) {
            if (existing != null && !existing.isCleared()) {
                existing.setCleared(true);
                existing.setAttemptsCount(attemptNumber);
                existing.setUpdatedAt(LocalDateTime.now());
                backlogRecordRepository.save(existing);
            }
            return;
        }

        FailureReason reason = explicitReason != null ? explicitReason : switch (status) {
            case AB -> FailureReason.ABSENT;
            case NE -> FailureReason.INSUFFICIENT_CIE;
            case DX -> FailureReason.ATTENDANCE_SHORTAGE;
            case F -> FailureReason.FAILED_SEE;
            default -> FailureReason.OTHER;
        };

        BacklogRecord rec = existing != null ? existing : new BacklogRecord();
        rec.setStudent(student);
        rec.setSemester(semester);
        rec.setSubject(subject);
        rec.setFailureReason(reason);
        rec.setStatusCode(status.name());
        rec.setCleared(false);
        rec.setAttemptsCount(attemptNumber);
        rec.setUpdatedAt(LocalDateTime.now());
        backlogRecordRepository.save(rec);
    }

    private Semester requireSemester(Long semesterId) {
        return semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND",
                        "Semester not found: " + semesterId));
    }

    private SchemeVersion requireSchemeVersion(Long svId) {
        return schemeVersionRepository.findById(svId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEME_VERSION_NOT_FOUND",
                        "Scheme version not found: " + svId));
    }

    private GradeResponse toGradeResponse(Grade g) {
        return new GradeResponse(
                g.getId(), g.getStudent().getId(), g.getSemester().getId(),
                g.getSubject().getId(), g.getSubject().getSubjectCode(), g.getSubject().getSubjectName(),
                g.getSchemeVersion().getId(), g.getCieMarks(), g.getSeeMarks(), g.getTotalMarks(),
                g.getGradeLetter(), g.getGradePoint(), g.getCredits(),
                g.getResultStatus(), g.getAttemptNumber()
        );
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "JSON_ERROR", "Failed to serialize breakdown");
        }
    }
}
