package edu.kvgce.campus360.backend.academics.controller;

import edu.kvgce.campus360.backend.academics.dto.RegulationRequest;
import edu.kvgce.campus360.backend.academics.dto.SchemeConfigResponses.GradeScaleResponse;
import edu.kvgce.campus360.backend.academics.dto.SchemeConfigResponses.RegulationResponse;
import edu.kvgce.campus360.backend.academics.dto.SchemeConfigResponses.SchemeResponse;
import edu.kvgce.campus360.backend.academics.dto.SchemeConfigResponses.SchemeVersionResponse;
import edu.kvgce.campus360.backend.academics.dto.SchemeConfigResponses.SubjectCreditResponse;
import edu.kvgce.campus360.backend.academics.dto.SchemeVersionRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectCreditRequest;
import edu.kvgce.campus360.backend.academics.entity.Regulation;
import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.academics.entity.SubjectCredit;
import edu.kvgce.campus360.backend.academics.service.SchemeConfigurationService;
import edu.kvgce.campus360.backend.assessment.dto.GradeScaleRequest;
import edu.kvgce.campus360.backend.assessment.entity.GradeScale;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/schemes")
public class SchemeConfigurationController {

    private final SchemeConfigurationService service;

    public SchemeConfigurationController(SchemeConfigurationService service) {
        this.service = service;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<SchemeResponse> listSchemes() {
        return service.listSchemes().stream()
                .map(s -> new SchemeResponse(s.getId(), s.getCode(), s.getName(), s.getUniversity(), s.getEffectiveFromYear(), s.isActive()))
                .toList();
    }

    @GetMapping("/{schemeId}/versions")
    @Transactional(readOnly = true)
    public List<SchemeVersionResponse> listVersions(@PathVariable Long schemeId) {
        return service.listSchemeVersions(schemeId).stream().map(this::toVersionResponse).toList();
    }

    @PostMapping("/versions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('VTU_SCHEME_CONFIGURE')")
    @Transactional
    public SchemeVersionResponse createVersion(@Valid @RequestBody SchemeVersionRequest req) {
        return toVersionResponse(service.createSchemeVersion(req));
    }

    @PostMapping("/versions/{versionId}/verify")
    @PreAuthorize("@perm.has('VTU_SCHEME_CONFIGURE')")
    @Transactional
    public SchemeVersionResponse verifyVersion(
            @PathVariable Long versionId, @RequestBody Map<String, String> body) {
        return toVersionResponse(service.verifySchemeVersion(versionId, body.get("officialSourceReference")));
    }

    @GetMapping("/versions/{versionId}/regulations")
    @Transactional(readOnly = true)
    public List<RegulationResponse> listRegulations(@PathVariable Long versionId) {
        return service.listRegulations(versionId).stream().map(this::toRegResponse).toList();
    }

    @PostMapping("/regulations")
    @PreAuthorize("@perm.has('VTU_SCHEME_CONFIGURE')")
    @Transactional
    public RegulationResponse saveRegulation(@Valid @RequestBody RegulationRequest req) {
        return toRegResponse(service.addOrUpdateRegulation(req));
    }

    @GetMapping("/versions/{versionId}/credits")
    @Transactional(readOnly = true)
    public List<SubjectCreditResponse> listCredits(@PathVariable Long versionId) {
        return service.listSubjectCredits(versionId).stream().map(this::toCreditResponse).toList();
    }

    @PostMapping("/credits")
    @PreAuthorize("@perm.has('VTU_SCHEME_CONFIGURE')")
    @Transactional
    public SubjectCreditResponse setCredits(@Valid @RequestBody SubjectCreditRequest req) {
        return toCreditResponse(service.setSubjectCredits(req));
    }

    @GetMapping("/versions/{versionId}/grade-scales")
    @Transactional(readOnly = true)
    public List<GradeScaleResponse> listGradeScales(@PathVariable Long versionId) {
        return service.listGradeScales(versionId).stream().map(this::toGradeScaleResponse).toList();
    }

    @PostMapping("/grade-scales")
    @PreAuthorize("@perm.has('VTU_SCHEME_CONFIGURE')")
    @Transactional
    public GradeScaleResponse saveGradeScale(@Valid @RequestBody GradeScaleRequest req) {
        return toGradeScaleResponse(service.addOrUpdateGradeScale(req));
    }

    private SchemeVersionResponse toVersionResponse(SchemeVersion sv) {
        return new SchemeVersionResponse(
                sv.getId(), sv.getScheme().getId(), sv.getScheme().getCode(), sv.getVersionCode(),
                sv.getEffectiveDate(), sv.getVerificationStatus(), sv.getOfficialSourceReference(),
                sv.getCieMaxMarks(), sv.getSeeMaxMarks(), sv.getMinCiePercent(), sv.getMinSeePercent(),
                sv.getMinTotalPercent(), sv.getPercentageFormulaType(), sv.isIncludeFailedInSgpaDenominator(),
                sv.getFirstYearMaxFailedCredits(), sv.getMaxDurationRegularYears(),
                sv.getMaxDurationLateralYears(), sv.getMinAttendancePercent(), sv.getApprovedBy(), sv.getApprovedAt());
    }

    private RegulationResponse toRegResponse(Regulation r) {
        return new RegulationResponse(r.getId(), r.getSchemeVersion().getId(), r.getRuleKey(),
                r.getRuleValueJson(), r.getDescription(), r.getVerificationStatus(), r.getCircularReference());
    }

    private SubjectCreditResponse toCreditResponse(SubjectCredit sc) {
        return new SubjectCreditResponse(sc.getId(), sc.getSubject().getId(), sc.getSubject().getSubjectCode(),
                sc.getSchemeVersion().getId(), sc.getCredits(), sc.getLectureHours(), sc.getTutorialHours(), sc.getPracticalHours());
    }

    private GradeScaleResponse toGradeScaleResponse(GradeScale gs) {
        return new GradeScaleResponse(gs.getId(), gs.getSchemeVersion().getId(), gs.getGradeLetter(),
                gs.getMinPercent(), gs.getMaxPercent(), gs.getGradePoint(), gs.isPass());
    }
}
