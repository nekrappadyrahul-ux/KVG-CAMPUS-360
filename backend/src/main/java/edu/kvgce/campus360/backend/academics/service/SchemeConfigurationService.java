package edu.kvgce.campus360.backend.academics.service;

import edu.kvgce.campus360.backend.academics.dto.RegulationRequest;
import edu.kvgce.campus360.backend.academics.dto.SchemeVersionRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectCreditRequest;
import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import edu.kvgce.campus360.backend.academics.entity.Regulation;
import edu.kvgce.campus360.backend.academics.entity.RegulationVerificationStatus;
import edu.kvgce.campus360.backend.academics.entity.Scheme;
import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.entity.SubjectCredit;
import edu.kvgce.campus360.backend.academics.entity.VerificationStatus;
import edu.kvgce.campus360.backend.academics.repository.RegulationRepository;
import edu.kvgce.campus360.backend.academics.repository.SchemeRepository;
import edu.kvgce.campus360.backend.academics.repository.SchemeVersionRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectCreditRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.assessment.dto.GradeScaleRequest;
import edu.kvgce.campus360.backend.assessment.entity.GradeScale;
import edu.kvgce.campus360.backend.assessment.repository.GradeScaleRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchemeConfigurationService {

    private final SchemeRepository schemeRepository;
    private final SchemeVersionRepository schemeVersionRepository;
    private final RegulationRepository regulationRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectCreditRepository subjectCreditRepository;
    private final GradeScaleRepository gradeScaleRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public SchemeConfigurationService(
            SchemeRepository schemeRepository,
            SchemeVersionRepository schemeVersionRepository,
            RegulationRepository regulationRepository,
            SubjectRepository subjectRepository,
            SubjectCreditRepository subjectCreditRepository,
            GradeScaleRepository gradeScaleRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService) {
        this.schemeRepository = schemeRepository;
        this.schemeVersionRepository = schemeVersionRepository;
        this.regulationRepository = regulationRepository;
        this.subjectRepository = subjectRepository;
        this.subjectCreditRepository = subjectCreditRepository;
        this.gradeScaleRepository = gradeScaleRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Scheme> listSchemes() {
        return schemeRepository.findAll();
    }

    @Transactional
    public SchemeVersion createSchemeVersion(SchemeVersionRequest req) {
        Scheme scheme = schemeRepository.findById(req.schemeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEME_NOT_FOUND",
                        "Scheme not found: " + req.schemeId()));
        if (schemeVersionRepository.existsBySchemeIdAndVersionCode(req.schemeId(), req.versionCode().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "SCHEME_VERSION_EXISTS",
                    "Version code already exists for scheme: " + req.versionCode());
        }

        SchemeVersion sv = new SchemeVersion();
        sv.setScheme(scheme);
        sv.setVersionCode(req.versionCode().trim());
        sv.setEffectiveDate(req.effectiveDate());
        // Always start as AWAITING_VERIFICATION until an authorized admin verifies with official circular
        sv.setVerificationStatus(VerificationStatus.AWAITING_VERIFICATION);
        sv.setOfficialSourceReference(req.officialSourceReference());
        sv.setSourceDocumentPath(req.sourceDocumentPath());
        sv.setCieMaxMarks(req.cieMaxMarks());
        sv.setSeeMaxMarks(req.seeMaxMarks());
        sv.setMinCiePercent(req.minCiePercent());
        sv.setMinSeePercent(req.minSeePercent());
        sv.setMinTotalPercent(req.minTotalPercent());
        sv.setPercentageFormulaType(req.percentageFormulaType() != null
                ? req.percentageFormulaType()
                : PercentageFormulaType.CGPA_TIMES_10);
        sv.setIncludeFailedInSgpaDenominator(req.includeFailedInSgpaDenominator() == null
                || req.includeFailedInSgpaDenominator());
        sv.setFirstYearMaxFailedCredits(req.firstYearMaxFailedCredits());
        sv.setMaxDurationRegularYears(req.maxDurationRegularYears());
        sv.setMaxDurationLateralYears(req.maxDurationLateralYears());
        sv.setMinAttendancePercent(req.minAttendancePercent());

        SchemeVersion saved = schemeVersionRepository.save(sv);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), "SCHEME_VERSION_CREATED",
                "scheme_versions", saved.getId().toString(),
                null, "\"" + saved.getVersionCode() + "\"",
                "Created scheme version awaiting official verification", "APPROVED",
                null, null, null);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<SchemeVersion> listSchemeVersions(Long schemeId) {
        return schemeVersionRepository.findBySchemeIdOrderByEffectiveDateDesc(schemeId);
    }

    @Transactional(readOnly = true)
    public SchemeVersion requireSchemeVersion(Long schemeVersionId) {
        return schemeVersionRepository.findById(schemeVersionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEME_VERSION_NOT_FOUND",
                        "Scheme version not found: " + schemeVersionId));
    }

    @Transactional
    public SchemeVersion verifySchemeVersion(Long schemeVersionId, String officialSourceReference) {
        if (officialSourceReference == null || officialSourceReference.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SOURCE_REFERENCE_REQUIRED",
                    "Official circular/source reference is required to verify a VTU scheme version.");
        }
        SchemeVersion sv = requireSchemeVersion(schemeVersionId);
        String oldStatus = sv.getVerificationStatus().name();
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        sv.setVerificationStatus(VerificationStatus.VERIFIED);
        sv.setOfficialSourceReference(officialSourceReference.trim());
        sv.setApprovedBy(actor.getUserId());
        sv.setApprovedAt(LocalDateTime.now());
        SchemeVersion saved = schemeVersionRepository.save(sv);
        auditService.record(actor.getUserId(), actor.getUsername(), "SCHEME_VERSION_VERIFIED",
                "scheme_versions", saved.getId().toString(),
                "\"" + oldStatus + "\"", "\"VERIFIED\"",
                "Verified against: " + officialSourceReference.trim(), "APPROVED",
                actor.getUserId(), null, null);
        return saved;
    }

    @Transactional
    public Regulation addOrUpdateRegulation(RegulationRequest req) {
        SchemeVersion sv = requireSchemeVersion(req.schemeVersionId());
        Regulation reg = regulationRepository
                .findBySchemeVersionIdAndRuleKey(req.schemeVersionId(), req.ruleKey().trim())
                .orElseGet(Regulation::new);
        reg.setSchemeVersion(sv);
        reg.setRuleKey(req.ruleKey().trim());
        reg.setRuleValueJson(req.ruleValueJson());
        reg.setDescription(req.description());
        reg.setCircularReference(req.circularReference());
        reg.setVerificationStatus(RegulationVerificationStatus.AWAITING_VERIFICATION);
        return regulationRepository.save(reg);
    }

    @Transactional(readOnly = true)
    public List<Regulation> listRegulations(Long schemeVersionId) {
        return regulationRepository.findBySchemeVersionId(schemeVersionId);
    }

    @Transactional
    public SubjectCredit setSubjectCredits(SubjectCreditRequest req) {
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND",
                        "Subject not found: " + req.subjectId()));
        SchemeVersion sv = requireSchemeVersion(req.schemeVersionId());
        SubjectCredit sc = subjectCreditRepository
                .findBySubjectIdAndSchemeVersionId(req.subjectId(), req.schemeVersionId())
                .orElseGet(SubjectCredit::new);
        sc.setSubject(subject);
        sc.setSchemeVersion(sv);
        sc.setCredits(req.credits());
        sc.setLectureHours(req.lectureHours());
        sc.setTutorialHours(req.tutorialHours());
        sc.setPracticalHours(req.practicalHours());
        return subjectCreditRepository.save(sc);
    }

    @Transactional(readOnly = true)
    public List<SubjectCredit> listSubjectCredits(Long schemeVersionId) {
        return subjectCreditRepository.findBySchemeVersionId(schemeVersionId);
    }

    @Transactional
    public GradeScale addOrUpdateGradeScale(GradeScaleRequest req) {
        if (req.minPercent().compareTo(req.maxPercent()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_GRADE_RANGE",
                    "minPercent cannot exceed maxPercent");
        }
        SchemeVersion sv = requireSchemeVersion(req.schemeVersionId());
        GradeScale gs = gradeScaleRepository
                .findBySchemeVersionIdAndGradeLetter(req.schemeVersionId(), req.gradeLetter().trim())
                .orElseGet(GradeScale::new);
        gs.setSchemeVersion(sv);
        gs.setGradeLetter(req.gradeLetter().trim());
        gs.setMinPercent(req.minPercent());
        gs.setMaxPercent(req.maxPercent());
        gs.setGradePoint(req.gradePoint());
        gs.setPass(req.pass());
        return gradeScaleRepository.save(gs);
    }

    @Transactional(readOnly = true)
    public List<GradeScale> listGradeScales(Long schemeVersionId) {
        return gradeScaleRepository.findBySchemeVersionIdOrderByMinPercentDesc(schemeVersionId);
    }
}
