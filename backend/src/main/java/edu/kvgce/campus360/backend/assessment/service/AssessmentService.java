package edu.kvgce.campus360.backend.assessment.service;

import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.repository.SubjectAllocationRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.assessment.dto.AssessmentRequest;
import edu.kvgce.campus360.backend.assessment.dto.AssessmentResponse;
import edu.kvgce.campus360.backend.assessment.dto.MarkEntryRequest;
import edu.kvgce.campus360.backend.assessment.dto.MarkResponse;
import edu.kvgce.campus360.backend.assessment.entity.Assessment;
import edu.kvgce.campus360.backend.assessment.entity.AssessmentLockStatus;
import edu.kvgce.campus360.backend.assessment.entity.Mark;
import edu.kvgce.campus360.backend.assessment.entity.MarkApprovalState;
import edu.kvgce.campus360.backend.assessment.entity.MarksHistory;
import edu.kvgce.campus360.backend.assessment.repository.AssessmentRepository;
import edu.kvgce.campus360.backend.assessment.repository.MarkRepository;
import edu.kvgce.campus360.backend.assessment.repository.MarksHistoryRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.repository.StudentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final MarkRepository markRepository;
    private final MarksHistoryRepository marksHistoryRepository;
    private final SubjectAllocationRepository subjectAllocationRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public AssessmentService(
            AssessmentRepository assessmentRepository,
            MarkRepository markRepository,
            MarksHistoryRepository marksHistoryRepository,
            SubjectAllocationRepository subjectAllocationRepository,
            AcademicYearRepository academicYearRepository,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            StudentRepository studentRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService) {
        this.assessmentRepository = assessmentRepository;
        this.markRepository = markRepository;
        this.marksHistoryRepository = marksHistoryRepository;
        this.subjectAllocationRepository = subjectAllocationRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public AssessmentResponse createAssessment(AssessmentRequest req) {
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACADEMIC_YEAR_NOT_FOUND",
                        "Academic year not found: " + req.academicYearId()));
        Semester semester = semesterRepository.findById(req.semesterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND",
                        "Semester not found: " + req.semesterId()));
        Section section = sectionRepository.findById(req.sectionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND",
                        "Section not found: " + req.sectionId()));
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND",
                        "Subject not found: " + req.subjectId()));

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceCanEnterMarks(actor, subject.getId(), section.getId(), ay.getId(), section.getDepartment().getId());

        Assessment a = new Assessment();
        a.setAcademicYear(ay);
        a.setSemester(semester);
        a.setSection(section);
        a.setSubject(subject);
        a.setAssessmentType(req.assessmentType());
        a.setTitle(req.title().trim());
        a.setMaxMarks(req.maxMarks());
        a.setWeightagePercent(req.weightagePercent());
        a.setAssessmentDate(req.assessmentDate());
        a.setLockStatus(AssessmentLockStatus.OPEN);
        a.setCreatedBy(actor.getUserId());

        Assessment saved = assessmentRepository.save(a);
        auditService.record(actor.getUserId(), actor.getUsername(), "ASSESSMENT_CREATED",
                "assessments", saved.getId().toString(),
                null, "\"" + saved.getAssessmentType().name() + "\"",
                "Created assessment: " + saved.getTitle(), "APPROVED",
                null, null, null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AssessmentResponse> listAssessments(Long sectionId, Long semesterId, Long subjectId) {
        List<Assessment> list = (subjectId != null)
                ? assessmentRepository.findBySectionIdAndSubjectIdAndSemesterIdOrderByAssessmentDateAscIdAsc(
                        sectionId, subjectId, semesterId)
                : assessmentRepository.findBySectionIdAndSemesterIdOrderByAssessmentDateAscIdAsc(sectionId, semesterId);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public List<MarkResponse> recordMarks(Long assessmentId, List<MarkEntryRequest> entries) {
        Assessment assessment = requireAssessment(assessmentId);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceCanEnterMarks(actor,
                assessment.getSubject().getId(),
                assessment.getSection().getId(),
                assessment.getAcademicYear().getId(),
                assessment.getSection().getDepartment().getId());

        if (assessment.getLockStatus() != AssessmentLockStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "ASSESSMENT_LOCKED",
                    "Cannot modify marks when assessment status is " + assessment.getLockStatus()
                            + ". Request authorized reopening first.");
        }

        List<MarkResponse> savedResponses = new ArrayList<>();
        for (MarkEntryRequest entry : entries) {
            if (!entry.absent()) {
                if (entry.obtainedMarks() == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "MARKS_REQUIRED",
                            "obtainedMarks is required when absent is false for student " + entry.studentId());
                }
                if (entry.obtainedMarks().compareTo(BigDecimal.ZERO) < 0
                        || entry.obtainedMarks().compareTo(assessment.getMaxMarks()) > 0) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "MARKS_OUT_OF_RANGE",
                            "obtainedMarks must be between 0 and " + assessment.getMaxMarks());
                }
            }

            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND",
                            "Student not found: " + entry.studentId()));

            Mark mark = markRepository.findByAssessmentIdAndStudentId(assessmentId, student.getId())
                    .orElse(null);

            BigDecimal oldMarks = null;
            String oldState = null;
            if (mark == null) {
                mark = new Mark();
                mark.setAssessment(assessment);
                mark.setStudent(student);
            } else {
                if (mark.getApprovalState() == MarkApprovalState.LOCKED
                        || mark.getApprovalState() == MarkApprovalState.PUBLISHED) {
                    throw new ApiException(HttpStatus.CONFLICT, "MARK_LOCKED",
                            "Mark for student " + student.getId() + " is " + mark.getApprovalState()
                                    + " and cannot be silently overwritten.");
                }
                oldMarks = mark.getObtainedMarks();
                oldState = mark.getApprovalState().name();
            }

            mark.setObtainedMarks(entry.absent() ? null : entry.obtainedMarks());
            mark.setAbsent(entry.absent());
            mark.setRemarks(entry.remarks());
            mark.setApprovalState(MarkApprovalState.DRAFT);
            mark.setEnteredBy(actor.getUserId());
            mark.setUpdatedAt(LocalDateTime.now());
            Mark saved = markRepository.save(mark);

            MarksHistory history = new MarksHistory();
            history.setMark(saved);
            history.setOldMarks(oldMarks);
            history.setNewMarks(saved.getObtainedMarks());
            history.setOldState(oldState);
            history.setNewState(saved.getApprovalState().name());
            history.setReason(entry.remarks() != null ? entry.remarks() : "Mark entry/update");
            history.setChangedBy(actor.getUserId());
            marksHistoryRepository.save(history);

            savedResponses.add(toMarkResponse(saved));
        }

        auditService.record(actor.getUserId(), actor.getUsername(), "MARKS_RECORDED",
                "assessments", assessmentId.toString(),
                null, "\"" + savedResponses.size() + " entries\"",
                "Recorded/updated marks for assessment " + assessmentId, "APPROVED",
                null, null, null);
        return savedResponses;
    }

    @Transactional
    public AssessmentResponse submitAssessmentMarks(Long assessmentId) {
        Assessment assessment = requireAssessment(assessmentId);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceCanEnterMarks(actor,
                assessment.getSubject().getId(),
                assessment.getSection().getId(),
                assessment.getAcademicYear().getId(),
                assessment.getSection().getDepartment().getId());

        if (assessment.getLockStatus() != AssessmentLockStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "ASSESSMENT_NOT_OPEN",
                    "Assessment must be OPEN to submit marks.");
        }
        List<Mark> marks = markRepository.findByAssessmentIdOrderByStudentIdAsc(assessmentId);
        for (Mark m : marks) {
            if (m.getApprovalState() == MarkApprovalState.DRAFT) {
                transitionMarkState(m, MarkApprovalState.SUBMITTED, actor.getUserId(), "Submitted by faculty");
            }
        }
        return toResponse(assessment);
    }

    @Transactional
    public AssessmentResponse hodApproveAssessment(Long assessmentId) {
        Assessment assessment = requireAssessment(assessmentId);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceDepartmentApproval(assessment.getSection().getDepartment().getId());

        List<Mark> marks = markRepository.findByAssessmentIdOrderByStudentIdAsc(assessmentId);
        for (Mark m : marks) {
            if (m.getApprovalState() == MarkApprovalState.DRAFT
                    || m.getApprovalState() == MarkApprovalState.SUBMITTED) {
                transitionMarkState(m, MarkApprovalState.HOD_APPROVED, actor.getUserId(), "Approved by HOD/authority");
            }
        }
        auditService.record(actor.getUserId(), actor.getUsername(), "MARKS_HOD_APPROVED",
                "assessments", assessmentId.toString(),
                null, "\"HOD_APPROVED\"", "Approved marks for assessment " + assessmentId, "APPROVED",
                actor.getUserId(), null, null);
        return toResponse(assessment);
    }

    @Transactional
    public AssessmentResponse lockAssessment(Long assessmentId) {
        Assessment assessment = requireAssessment(assessmentId);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceDepartmentApproval(assessment.getSection().getDepartment().getId());

        String oldLock = assessment.getLockStatus().name();
        assessment.setLockStatus(AssessmentLockStatus.LOCKED);
        Assessment saved = assessmentRepository.save(assessment);

        List<Mark> marks = markRepository.findByAssessmentIdOrderByStudentIdAsc(assessmentId);
        for (Mark m : marks) {
            if (m.getApprovalState() != MarkApprovalState.LOCKED
                    && m.getApprovalState() != MarkApprovalState.PUBLISHED) {
                transitionMarkState(m, MarkApprovalState.LOCKED, actor.getUserId(), "Assessment locked");
            }
        }
        auditService.record(actor.getUserId(), actor.getUsername(), "ASSESSMENT_LOCKED",
                "assessments", assessmentId.toString(),
                "\"" + oldLock + "\"", "\"LOCKED\"", "Locked assessment and marks", "APPROVED",
                actor.getUserId(), null, null);
        return toResponse(saved);
    }

    @Transactional
    public AssessmentResponse reopenAssessment(Long assessmentId, String reason) {
        Assessment assessment = requireAssessment(assessmentId);
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        enforceDepartmentApproval(assessment.getSection().getDepartment().getId());

        String oldLock = assessment.getLockStatus().name();
        if (assessment.getLockStatus() == AssessmentLockStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_OPEN", "Assessment is already OPEN.");
        }
        assessment.setLockStatus(AssessmentLockStatus.OPEN);
        Assessment saved = assessmentRepository.save(assessment);

        List<Mark> marks = markRepository.findByAssessmentIdOrderByStudentIdAsc(assessmentId);
        for (Mark m : marks) {
            transitionMarkState(m, MarkApprovalState.DRAFT, actor.getUserId(), "Reopened: " + reason);
        }
        auditService.record(actor.getUserId(), actor.getUsername(), "ASSESSMENT_REOPENED",
                "assessments", assessmentId.toString(),
                "\"" + oldLock + "\"", "\"OPEN\"", reason, "APPROVED",
                actor.getUserId(), null, null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MarkResponse> getMarks(Long assessmentId) {
        requireAssessment(assessmentId);
        return markRepository.findByAssessmentIdOrderByStudentIdAsc(assessmentId).stream()
                .map(this::toMarkResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarksHistory> getMarkHistory(Long markId) {
        return marksHistoryRepository.findByMarkIdOrderByChangedAtDescIdDesc(markId);
    }

    private void transitionMarkState(Mark m, MarkApprovalState newState, Long actorUserId, String reason) {
        String oldState = m.getApprovalState().name();
        m.setApprovalState(newState);
        m.setUpdatedAt(LocalDateTime.now());
        Mark saved = markRepository.save(m);

        MarksHistory h = new MarksHistory();
        h.setMark(saved);
        h.setOldMarks(saved.getObtainedMarks());
        h.setNewMarks(saved.getObtainedMarks());
        h.setOldState(oldState);
        h.setNewState(newState.name());
        h.setReason(reason);
        h.setChangedBy(actorUserId);
        marksHistoryRepository.save(h);
    }

    private void enforceCanEnterMarks(
            AuthenticatedUser actor, Long subjectId, Long sectionId, Long academicYearId, Long departmentId) {
        if (scopeSecurityService.has("RESULTS_PUBLISH")
                || (scopeSecurityService.has("MARKS_APPROVE_DEPARTMENT")
                        && scopeSecurityService.canAccessDepartment(departmentId))) {
            return;
        }
        boolean allocated = subjectAllocationRepository
                .existsBySubjectIdAndSectionIdAndAcademicYearIdAndEmployeeUserIdAndActiveTrue(
                        subjectId, sectionId, academicYearId, actor.getUserId());
        if (!allocated) {
            throw new AccessDeniedException(
                    "You are not allocated to teach this subject for this section and academic year.");
        }
    }

    private void enforceDepartmentApproval(Long departmentId) {
        if (scopeSecurityService.has("RESULTS_PUBLISH")) {
            return;
        }
        if (scopeSecurityService.has("MARKS_APPROVE_DEPARTMENT")
                && scopeSecurityService.canAccessDepartment(departmentId)) {
            return;
        }
        throw new AccessDeniedException("Not authorized to approve, lock, or reopen marks for this department.");
    }

    private Assessment requireAssessment(Long id) {
        return assessmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ASSESSMENT_NOT_FOUND",
                        "Assessment not found: " + id));
    }

    private AssessmentResponse toResponse(Assessment a) {
        return new AssessmentResponse(
                a.getId(),
                a.getAcademicYear().getId(),
                a.getSemester().getId(),
                a.getSection().getId(),
                a.getSubject().getId(),
                a.getSubject().getSubjectCode(),
                a.getAssessmentType(),
                a.getTitle(),
                a.getMaxMarks(),
                a.getWeightagePercent(),
                a.getAssessmentDate(),
                a.getLockStatus(),
                a.getCreatedBy()
        );
    }

    private MarkResponse toMarkResponse(Mark m) {
        return new MarkResponse(
                m.getId(),
                m.getAssessment().getId(),
                m.getStudent().getId(),
                m.getStudent().getUsn(),
                m.getObtainedMarks(),
                m.isAbsent(),
                m.getRemarks(),
                m.getApprovalState(),
                m.getEnteredBy(),
                m.getVersion(),
                m.getUpdatedAt()
        );
    }
}
