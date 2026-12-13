package edu.kvgce.campus360.backend.attendance.service;

import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.repository.SubjectAllocationRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.attendance.dto.AttendanceCorrectionRequest;
import edu.kvgce.campus360.backend.attendance.dto.AttendanceCorrectionResponse;
import edu.kvgce.campus360.backend.attendance.dto.ClassSessionResponse;
import edu.kvgce.campus360.backend.attendance.dto.MarkSessionAttendanceRequest;
import edu.kvgce.campus360.backend.attendance.dto.StudentAttendanceSummaryResponse;
import edu.kvgce.campus360.backend.attendance.dto.StudentAttendanceSummaryResponse.SubjectAttendanceBreakdown;
import edu.kvgce.campus360.backend.attendance.entity.AttendanceApproval;
import edu.kvgce.campus360.backend.attendance.entity.AttendanceCorrection;
import edu.kvgce.campus360.backend.attendance.entity.AttendanceRecord;
import edu.kvgce.campus360.backend.attendance.entity.AttendanceStatus;
import edu.kvgce.campus360.backend.attendance.entity.ClassSession;
import edu.kvgce.campus360.backend.attendance.entity.CorrectionDecision;
import edu.kvgce.campus360.backend.attendance.repository.AttendanceApprovalRepository;
import edu.kvgce.campus360.backend.attendance.repository.AttendanceCorrectionRepository;
import edu.kvgce.campus360.backend.attendance.repository.AttendanceRecordRepository;
import edu.kvgce.campus360.backend.attendance.repository.ClassSessionRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Classroom;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.repository.ClassroomRepository;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.institution.service.AcademicCalendarService;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.entity.ApprovalStatus;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.service.StudentService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {

    private static final Set<AttendanceStatus> ATTENDED_STATUSES = EnumSet.of(
            AttendanceStatus.PRESENT,
            AttendanceStatus.LATE,
            AttendanceStatus.ON_DUTY,
            AttendanceStatus.MEDICAL_LEAVE,
            AttendanceStatus.APPROVED_LEAVE
    );

    private final ClassSessionRepository classSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceCorrectionRepository correctionRepository;
    private final AttendanceApprovalRepository approvalRepository;
    private final SubjectAllocationRepository subjectAllocationRepository;
    private final AcademicCalendarService academicCalendarService;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final EmployeeRepository employeeRepository;
    private final StudentService studentService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public AttendanceService(
            ClassSessionRepository classSessionRepository,
            AttendanceRecordRepository attendanceRecordRepository,
            AttendanceCorrectionRepository correctionRepository,
            AttendanceApprovalRepository approvalRepository,
            SubjectAllocationRepository subjectAllocationRepository,
            AcademicCalendarService academicCalendarService,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            ClassroomRepository classroomRepository,
            EmployeeRepository employeeRepository,
            StudentService studentService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.classSessionRepository = classSessionRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.correctionRepository = correctionRepository;
        this.approvalRepository = approvalRepository;
        this.subjectAllocationRepository = subjectAllocationRepository;
        this.academicCalendarService = academicCalendarService;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.employeeRepository = employeeRepository;
        this.studentService = studentService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public ClassSessionResponse markSessionAttendance(MarkSessionAttendanceRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "End time must be after start time");
        }
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        Section section = sectionRepository.findById(request.sectionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found"));
        AcademicYear ay = academicCalendarService.requireAcademicYear(request.academicYearId());
        Semester sem = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND", "Semester not found"));

        boolean allocated = subjectAllocationRepository
                .existsBySubjectIdAndSectionIdAndAcademicYearIdAndEmployeeUserIdAndActiveTrue(
                        subject.getId(), section.getId(), ay.getId(), actor.getUserId());
        if (!allocated && !scopeSecurityService.has("DEPARTMENT_MANAGE_ALL")) {
            throw new AccessDeniedException("Faculty is not allocated to subject " + subject.getSubjectCode()
                    + " for section " + section.getSectionCode());
        }

        Employee faculty = employeeRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "EMPLOYEE_PROFILE_REQUIRED",
                        "No employee profile linked to authenticated user"));
        Classroom room = request.classroomId() != null
                ? classroomRepository.findById(request.classroomId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CLASSROOM_NOT_FOUND", "Classroom not found"))
                : null;

        BigDecimal hours = request.hoursCount() != null ? request.hoursCount() : BigDecimal.ONE;
        ClassSession session = new ClassSession();
        session.setAcademicYear(ay);
        session.setDepartment(section.getDepartment());
        session.setSemester(sem);
        session.setSection(section);
        session.setSubject(subject);
        session.setFaculty(faculty);
        session.setClassroom(room);
        session.setSessionDate(request.sessionDate());
        session.setStartTime(request.startTime());
        session.setEndTime(request.endTime());
        session.setHoursCount(hours);
        session.setTopicCovered(request.topicCovered());
        session.setSubmittedAt(LocalDateTime.now());
        ClassSession savedSession = classSessionRepository.save(session);

        int count = 0;
        for (MarkSessionAttendanceRequest.StudentMarkEntry entry : request.entries()) {
            Student student = studentService.requireStudent(entry.studentId());
            AttendanceRecord record = new AttendanceRecord();
            record.setClassSession(savedSession);
            record.setStudent(student);
            record.setStatus(entry.status());
            record.setMarkedBy(actor.getUserId());
            attendanceRecordRepository.save(record);
            count++;
        }

        auditService.record(actor.getUserId(), actor.getUsername(), "ATTENDANCE_SESSION_SUBMIT", "ClassSession",
                String.valueOf(savedSession.getId()), null, null,
                "Marked attendance for " + count + " students in " + subject.getSubjectCode(),
                "COMPLETED", null, null, null);

        return new ClassSessionResponse(
                savedSession.getId(), subject.getId(), subject.getSubjectCode(),
                section.getId(), section.getSectionCode(), savedSession.getSessionDate(),
                savedSession.getStartTime(), savedSession.getEndTime(), savedSession.getHoursCount(), count
        );
    }

    @Transactional
    public AttendanceCorrectionResponse requestCorrection(AttendanceCorrectionRequest request) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        AttendanceRecord record = attendanceRecordRepository.findById(request.attendanceRecordId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ATTENDANCE_RECORD_NOT_FOUND", "Attendance record not found"));

        AttendanceCorrection correction = new AttendanceCorrection();
        correction.setAttendanceRecord(record);
        correction.setOldStatus(record.getStatus().name());
        correction.setNewStatus(request.newStatus().name());
        correction.setReason(request.reason().trim());
        correction.setRequestedBy(actor.getUserId());
        correction.setStatus(ApprovalStatus.PENDING);
        AttendanceCorrection saved = correctionRepository.save(correction);

        auditService.record(actor.getUserId(), actor.getUsername(), "ATTENDANCE_CORRECTION_REQUEST", "AttendanceCorrection",
                String.valueOf(saved.getId()),
                "\"" + saved.getOldStatus() + "\"",
                "\"" + saved.getNewStatus() + "\"",
                saved.getReason(),
                "PENDING", null, null, null);
        return toCorrectionResponse(saved);
    }

    @Transactional
    public AttendanceCorrectionResponse decideCorrection(Long correctionId, CorrectionDecision decision, String remarks) {
        AuthenticatedUser approver = scopeSecurityService.requireCurrentUser();
        AttendanceCorrection correction = correctionRepository.findById(correctionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CORRECTION_NOT_FOUND", "Attendance correction not found"));
        if (correction.getStatus() != ApprovalStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_APPROVAL_STATE", "Only PENDING corrections can be decided");
        }
        AttendanceRecord record = correction.getAttendanceRecord();
        Long deptId = record.getClassSession().getDepartment().getId();
        if (!scopeSecurityService.has("ATTENDANCE_CORRECT_APPROVE")
                || (!scopeSecurityService.canReadCollegeStructure() && !scopeSecurityService.canAccessDepartment(deptId))) {
            throw new AccessDeniedException("Not authorized to approve attendance corrections for department " + deptId);
        }

        AttendanceApproval approval = new AttendanceApproval();
        approval.setCorrection(correction);
        approval.setApproverUserId(approver.getUserId());
        approval.setDecision(decision);
        approval.setRemarks(remarks);
        approvalRepository.save(approval);

        if (decision == CorrectionDecision.APPROVED) {
            correction.setStatus(ApprovalStatus.APPROVED);
            record.setStatus(AttendanceStatus.valueOf(correction.getNewStatus()));
            attendanceRecordRepository.save(record);
        } else {
            correction.setStatus(ApprovalStatus.REJECTED);
        }
        AttendanceCorrection saved = correctionRepository.save(correction);

        auditService.record(approver.getUserId(), approver.getUsername(), "ATTENDANCE_CORRECTION_" + decision.name(),
                "AttendanceRecord", String.valueOf(record.getId()),
                "\"" + correction.getOldStatus() + "\"",
                "\"" + correction.getNewStatus() + "\"",
                correction.getReason() + (remarks != null ? " | " + remarks : ""),
                decision.name(), approver.getUserId(), null, null);
        return toCorrectionResponse(saved);
    }

    @Transactional(readOnly = true)
    public StudentAttendanceSummaryResponse getStudentSummary(Long studentId, Long semesterId, BigDecimal thresholdPercent) {
        Student student = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(student);

        BigDecimal threshold = thresholdPercent != null ? thresholdPercent : new BigDecimal("75.00");
        List<AttendanceRecord> records = attendanceRecordRepository.findStudentRecords(studentId, semesterId, null);

        Map<Long, SubjectAccumulator> bySubject = new LinkedHashMap<>();
        BigDecimal totalConducted = BigDecimal.ZERO;
        BigDecimal totalAttended = BigDecimal.ZERO;

        for (AttendanceRecord ar : records) {
            BigDecimal hrs = ar.getClassSession().getHoursCount();
            boolean attended = ATTENDED_STATUSES.contains(ar.getStatus());
            Subject subj = ar.getClassSession().getSubject();

            SubjectAccumulator acc = bySubject.computeIfAbsent(subj.getId(),
                    k -> new SubjectAccumulator(subj.getId(), subj.getSubjectCode(), subj.getSubjectName()));
            acc.conducted = acc.conducted.add(hrs);
            totalConducted = totalConducted.add(hrs);
            if (attended) {
                acc.attended = acc.attended.add(hrs);
                totalAttended = totalAttended.add(hrs);
            }
        }

        List<SubjectAttendanceBreakdown> subjects = new ArrayList<>();
        for (SubjectAccumulator acc : bySubject.values()) {
            BigDecimal pct = percentage(acc.attended, acc.conducted);
            subjects.add(new SubjectAttendanceBreakdown(
                    acc.subjectId, acc.code, acc.name, acc.conducted, acc.attended, pct,
                    pct.compareTo(threshold) < 0 && acc.conducted.compareTo(BigDecimal.ZERO) > 0
            ));
        }

        BigDecimal overall = percentage(totalAttended, totalConducted);
        boolean alert = totalConducted.compareTo(BigDecimal.ZERO) > 0 && overall.compareTo(threshold) < 0;
        return new StudentAttendanceSummaryResponse(
                student.getId(), student.getFullName(), student.getUsn(),
                totalConducted, totalAttended, overall, alert, threshold, subjects
        );
    }

    private static BigDecimal percentage(BigDecimal attended, BigDecimal conducted) {
        if (conducted.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return attended.multiply(new BigDecimal("100"))
                .divide(conducted, 2, RoundingMode.HALF_UP);
    }

    private AttendanceCorrectionResponse toCorrectionResponse(AttendanceCorrection c) {
        return new AttendanceCorrectionResponse(
                c.getId(), c.getAttendanceRecord().getId(), c.getAttendanceRecord().getStudent().getId(),
                c.getOldStatus(), c.getNewStatus(), c.getReason(), c.getStatus(), c.getRequestedAt()
        );
    }

    private static class SubjectAccumulator {
        final Long subjectId;
        final String code;
        final String name;
        BigDecimal conducted = BigDecimal.ZERO;
        BigDecimal attended = BigDecimal.ZERO;

        SubjectAccumulator(Long subjectId, String code, String name) {
            this.subjectId = subjectId;
            this.code = code;
            this.name = name;
        }
    }
}
