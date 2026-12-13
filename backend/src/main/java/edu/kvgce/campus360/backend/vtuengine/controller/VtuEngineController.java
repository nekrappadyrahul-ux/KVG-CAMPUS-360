package edu.kvgce.campus360.backend.vtuengine.controller;

import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.BacklogItemResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.CgpaProgressionResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.GradeResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.RecordSubjectGradeRequest;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SgpaCalculationResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SimulatorCalculationRequest;
import edu.kvgce.campus360.backend.vtuengine.service.VtuCalculationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vtu")
public class VtuEngineController {

    private final VtuCalculationService service;

    public VtuEngineController(VtuCalculationService service) {
        this.service = service;
    }

    @PostMapping("/grades")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('RESULTS_PUBLISH') or @perm.has('MARKS_APPROVE_DEPARTMENT')")
    public GradeResponse recordGrade(@Valid @RequestBody RecordSubjectGradeRequest req) {
        return service.recordSubjectGrade(req);
    }

    @PostMapping("/students/{studentId}/semesters/{semesterId}/sgpa")
    @PreAuthorize("@perm.has('RESULTS_PUBLISH') or @perm.has('MARKS_APPROVE_DEPARTMENT')")
    public SgpaCalculationResponse computeSgpa(
            @PathVariable Long studentId,
            @PathVariable Long semesterId,
            @RequestParam Long schemeVersionId,
            @RequestParam(defaultValue = "false") boolean publish) {
        return service.calculateAndPersistSemesterResult(studentId, semesterId, schemeVersionId, publish);
    }

    @PostMapping("/students/{studentId}/semesters/{semesterId}/cgpa-progression")
    @PreAuthorize("@perm.has('RESULTS_PUBLISH') or @perm.has('MARKS_APPROVE_DEPARTMENT')")
    public CgpaProgressionResponse computeCgpaAndProgression(
            @PathVariable Long studentId,
            @PathVariable Long semesterId,
            @RequestParam Long schemeVersionId) {
        return service.calculateAndPersistCgpaAndProgression(studentId, semesterId, schemeVersionId);
    }

    @GetMapping("/students/{studentId}/backlogs")
    @PreAuthorize("isAuthenticated()")
    public List<BacklogItemResponse> getBacklogs(@PathVariable Long studentId) {
        return service.getStudentBacklogs(studentId);
    }

    @PostMapping("/calculator/simulate")
    @PreAuthorize("isAuthenticated()")
    public SgpaCalculationResponse simulate(@Valid @RequestBody SimulatorCalculationRequest req) {
        return service.simulateCalculation(req);
    }
}
