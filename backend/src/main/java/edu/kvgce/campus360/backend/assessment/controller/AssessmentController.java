package edu.kvgce.campus360.backend.assessment.controller;

import edu.kvgce.campus360.backend.assessment.dto.AssessmentRequest;
import edu.kvgce.campus360.backend.assessment.dto.AssessmentResponse;
import edu.kvgce.campus360.backend.assessment.dto.MarkEntryRequest;
import edu.kvgce.campus360.backend.assessment.dto.MarkReopenRequest;
import edu.kvgce.campus360.backend.assessment.dto.MarkResponse;
import edu.kvgce.campus360.backend.assessment.dto.MarksHistoryResponse;
import edu.kvgce.campus360.backend.assessment.service.AssessmentService;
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
@RequestMapping("/api/v1/assessments")
public class AssessmentController {

    private final AssessmentService service;

    public AssessmentController(AssessmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public AssessmentResponse create(@Valid @RequestBody AssessmentRequest req) {
        return service.createAssessment(req);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<AssessmentResponse> list(
            @RequestParam Long sectionId,
            @RequestParam Long semesterId,
            @RequestParam(required = false) Long subjectId) {
        return service.listAssessments(sectionId, semesterId, subjectId);
    }

    @PostMapping("/{assessmentId}/marks")
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public List<MarkResponse> recordMarks(
            @PathVariable Long assessmentId,
            @Valid @RequestBody List<MarkEntryRequest> entries) {
        return service.recordMarks(assessmentId, entries);
    }

    @GetMapping("/{assessmentId}/marks")
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH') or @perm.has('STUDENT_READ_MENTEES')")
    public List<MarkResponse> getMarks(@PathVariable Long assessmentId) {
        return service.getMarks(assessmentId);
    }

    @GetMapping("/marks/{markId}/history")
    @PreAuthorize("@perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH') or @perm.has('AUDIT_READ')")
    public List<MarksHistoryResponse> getHistory(@PathVariable Long markId) {
        return service.getMarkHistory(markId).stream()
                .map(h -> new MarksHistoryResponse(h.getId(), h.getMark().getId(), h.getOldMarks(),
                        h.getNewMarks(), h.getOldState(), h.getNewState(), h.getReason(),
                        h.getChangedBy(), h.getChangedAt()))
                .toList();
    }

    @PostMapping("/{assessmentId}/submit")
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public AssessmentResponse submit(@PathVariable Long assessmentId) {
        return service.submitAssessmentMarks(assessmentId);
    }

    @PostMapping("/{assessmentId}/approve")
    @PreAuthorize("@perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public AssessmentResponse approve(@PathVariable Long assessmentId) {
        return service.hodApproveAssessment(assessmentId);
    }

    @PostMapping("/{assessmentId}/lock")
    @PreAuthorize("@perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public AssessmentResponse lock(@PathVariable Long assessmentId) {
        return service.lockAssessment(assessmentId);
    }

    @PostMapping("/{assessmentId}/reopen")
    @PreAuthorize("@perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public AssessmentResponse reopen(
            @PathVariable Long assessmentId,
            @Valid @RequestBody MarkReopenRequest req) {
        return service.reopenAssessment(assessmentId, req.reason());
    }
}
