package edu.kvgce.campus360.backend.examination.service;

import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.AllocateSeatRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.AssignInvigilatorRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.CreateCentreRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.CreateExamRoomRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.CreateSessionRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.ExamAttendanceRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.HallTicketResponse;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.RegisterExamRequest;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.RegistrationResponse;
import edu.kvgce.campus360.backend.examination.dto.ExaminationDtos.SessionResponse;
import edu.kvgce.campus360.backend.examination.entity.ExamCentre;
import edu.kvgce.campus360.backend.examination.entity.ExamRegistration;
import edu.kvgce.campus360.backend.examination.entity.ExamRegistrationStatus;
import edu.kvgce.campus360.backend.examination.entity.ExamRoom;
import edu.kvgce.campus360.backend.examination.entity.ExamSessionStatus;
import edu.kvgce.campus360.backend.examination.entity.ExaminationAttendance;
import edu.kvgce.campus360.backend.examination.entity.ExaminationSession;
import edu.kvgce.campus360.backend.examination.entity.HallTicket;
import edu.kvgce.campus360.backend.examination.entity.Invigilator;
import edu.kvgce.campus360.backend.examination.entity.SeatingAllocation;
import edu.kvgce.campus360.backend.examination.repository.ExamCentreRepository;
import edu.kvgce.campus360.backend.examination.repository.ExamRegistrationRepository;
import edu.kvgce.campus360.backend.examination.repository.ExamRoomRepository;
import edu.kvgce.campus360.backend.examination.repository.ExaminationAttendanceRepository;
import edu.kvgce.campus360.backend.examination.repository.ExaminationSessionRepository;
import edu.kvgce.campus360.backend.examination.repository.HallTicketRepository;
import edu.kvgce.campus360.backend.examination.repository.InvigilatorRepository;
import edu.kvgce.campus360.backend.examination.repository.SeatingAllocationRepository;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Classroom;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.ClassroomRepository;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.service.StudentService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExaminationService {

    private final ExaminationSessionRepository sessionRepository;
    private final ExamCentreRepository centreRepository;
    private final ExamRoomRepository roomRepository;
    private final ExamRegistrationRepository registrationRepository;
    private final SeatingAllocationRepository seatingRepository;
    private final InvigilatorRepository invigilatorRepository;
    private final HallTicketRepository hallTicketRepository;
    private final ExaminationAttendanceRepository examAttendanceRepository;
    private final CollegeRepository collegeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final ClassroomRepository classroomRepository;
    private final SubjectRepository subjectRepository;
    private final EmployeeRepository employeeRepository;
    private final StudentService studentService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public ExaminationService(
            ExaminationSessionRepository sessionRepository,
            ExamCentreRepository centreRepository,
            ExamRoomRepository roomRepository,
            ExamRegistrationRepository registrationRepository,
            SeatingAllocationRepository seatingRepository,
            InvigilatorRepository invigilatorRepository,
            HallTicketRepository hallTicketRepository,
            ExaminationAttendanceRepository examAttendanceRepository,
            CollegeRepository collegeRepository,
            AcademicYearRepository academicYearRepository,
            ClassroomRepository classroomRepository,
            SubjectRepository subjectRepository,
            EmployeeRepository employeeRepository,
            StudentService studentService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService) {
        this.sessionRepository = sessionRepository;
        this.centreRepository = centreRepository;
        this.roomRepository = roomRepository;
        this.registrationRepository = registrationRepository;
        this.seatingRepository = seatingRepository;
        this.invigilatorRepository = invigilatorRepository;
        this.hallTicketRepository = hallTicketRepository;
        this.examAttendanceRepository = examAttendanceRepository;
        this.collegeRepository = collegeRepository;
        this.academicYearRepository = academicYearRepository;
        this.classroomRepository = classroomRepository;
        this.subjectRepository = subjectRepository;
        this.employeeRepository = employeeRepository;
        this.studentService = studentService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public SessionResponse createSession(CreateSessionRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "endDate cannot precede startDate");
        }
        College college = collegeRepository.findById(req.collegeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        ExaminationSession s = new ExaminationSession();
        s.setCollege(college);
        s.setAcademicYear(ay);
        s.setTitle(req.title().trim());
        s.setExamType(req.examType());
        s.setStartDate(req.startDate());
        s.setEndDate(req.endDate());
        s.setStatus(ExamSessionStatus.REGISTRATION_OPEN);
        ExaminationSession saved = sessionRepository.save(s);
        return toSessionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listSessions(Long collegeId) {
        return sessionRepository.findByCollegeIdOrderByStartDateDesc(collegeId).stream()
                .map(this::toSessionResponse).toList();
    }

    @Transactional
    public Long createCentre(CreateCentreRequest req) {
        College college = collegeRepository.findById(req.collegeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        ExamCentre c = new ExamCentre();
        c.setCollege(college);
        c.setCentreCode(req.centreCode().trim());
        c.setName(req.name().trim());
        return centreRepository.save(c).getId();
    }

    @Transactional
    public Long createExamRoom(CreateExamRoomRequest req) {
        ExamCentre centre = centreRepository.findById(req.examCentreId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CENTRE_NOT_FOUND", "Exam centre not found"));
        Classroom room = classroomRepository.findById(req.classroomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CLASSROOM_NOT_FOUND", "Classroom not found"));
        ExamRoom er = new ExamRoom();
        er.setExamCentre(centre);
        er.setClassroom(room);
        er.setSeatingCapacity(req.seatingCapacity());
        return roomRepository.save(er).getId();
    }

    @Transactional
    public RegistrationResponse registerStudent(RegisterExamRequest req) {
        ExaminationSession session = requireSession(req.examinationSessionId());
        Student student = studentService.requireStudent(req.studentId());
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found"));

        ExamRegistration reg = new ExamRegistration();
        reg.setExaminationSession(session);
        reg.setStudent(student);
        reg.setSubject(subject);
        reg.setRegistrationType(req.registrationType());
        reg.setFeePaid(req.feePaid());
        reg.setEligible(true);
        reg.setStatus(ExamRegistrationStatus.APPLIED);
        return toRegResponse(registrationRepository.save(reg));
    }

    @Transactional
    public RegistrationResponse approveRegistration(Long registrationId) {
        ExamRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", "Registration not found"));
        reg.setStatus(ExamRegistrationStatus.APPROVED);
        return toRegResponse(registrationRepository.save(reg));
    }

    @Transactional
    public Long allocateSeat(AllocateSeatRequest req) {
        ExaminationSession session = requireSession(req.examinationSessionId());
        ExamRoom room = roomRepository.findById(req.examRoomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXAM_ROOM_NOT_FOUND", "Exam room not found"));
        long count = seatingRepository.countByExamRoomIdAndExamDateAndSessionSlot(
                room.getId(), req.examDate(), req.sessionSlot());
        if (count >= room.getSeatingCapacity()) {
            throw new ApiException(HttpStatus.CONFLICT, "EXAM_ROOM_FULL", "Exam room seating capacity reached");
        }
        Student student = studentService.requireStudent(req.studentId());
        SeatingAllocation sa = new SeatingAllocation();
        sa.setExaminationSession(session);
        sa.setExamRoom(room);
        sa.setStudent(student);
        sa.setSeatNumber(req.seatNumber().trim());
        sa.setExamDate(req.examDate());
        sa.setSessionSlot(req.sessionSlot());
        return seatingRepository.save(sa).getId();
    }

    @Transactional
    public Long assignInvigilator(AssignInvigilatorRequest req) {
        ExaminationSession session = requireSession(req.examinationSessionId());
        ExamRoom room = roomRepository.findById(req.examRoomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXAM_ROOM_NOT_FOUND", "Exam room not found"));
        Employee emp = employeeRepository.findById(req.employeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EMPLOYEE_NOT_FOUND", "Employee not found"));
        Invigilator inv = new Invigilator();
        inv.setExaminationSession(session);
        inv.setExamRoom(room);
        inv.setEmployee(emp);
        inv.setDutyDate(req.dutyDate());
        inv.setSessionSlot(req.sessionSlot());
        return invigilatorRepository.save(inv).getId();
    }

    @Transactional
    public HallTicketResponse issueHallTicket(Long sessionId, Long studentId) {
        ExaminationSession session = requireSession(sessionId);
        Student student = studentService.requireStudent(studentId);
        List<ExamRegistration> regs = registrationRepository.findByExaminationSessionIdAndStudentId(sessionId, studentId);
        boolean hasApproved = regs.stream().anyMatch(r ->
                r.getStatus() == ExamRegistrationStatus.APPROVED
                        || r.getStatus() == ExamRegistrationStatus.HALL_TICKET_ISSUED);
        if (!hasApproved) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_APPROVED_EXAM_REGISTRATIONS",
                    "Student has no approved subject registrations for this examination session.");
        }

        HallTicket ticket = hallTicketRepository.findByExaminationSessionIdAndStudentId(sessionId, studentId)
                .orElse(null);
        if (ticket == null) {
            AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
            ticket = new HallTicket();
            ticket.setExaminationSession(session);
            ticket.setStudent(student);
            ticket.setTicketNumber("HT-" + sessionId + "-" + studentId + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            ticket.setIssuedBy(actor.getUserId());
            ticket = hallTicketRepository.save(ticket);

            for (ExamRegistration r : regs) {
                if (r.getStatus() == ExamRegistrationStatus.APPROVED) {
                    r.setStatus(ExamRegistrationStatus.HALL_TICKET_ISSUED);
                    registrationRepository.save(r);
                }
            }
            auditService.record(actor.getUserId(), actor.getUsername(), "HALL_TICKET_ISSUED",
                    "hall_tickets", ticket.getId().toString(), null,
                    "\"" + ticket.getTicketNumber() + "\"",
                    "Issued hall ticket for student " + studentId, "APPROVED",
                    actor.getUserId(), null, null);
        }

        return new HallTicketResponse(ticket.getId(), session.getId(), session.getTitle(),
                student.getId(), student.getUsn(), ticket.getTicketNumber(), ticket.getIssuedAt());
    }

    @Transactional(readOnly = true)
    public List<HallTicketResponse> getStudentHallTickets(Long studentId) {
        Student student = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(student);
        return hallTicketRepository.findByStudentIdOrderByIssuedAtDesc(studentId).stream()
                .map(t -> new HallTicketResponse(t.getId(), t.getExaminationSession().getId(),
                        t.getExaminationSession().getTitle(), student.getId(), student.getUsn(),
                        t.getTicketNumber(), t.getIssuedAt()))
                .toList();
    }

    @Transactional
    public Long recordExamAttendance(ExamAttendanceRequest req) {
        ExaminationSession session = requireSession(req.examinationSessionId());
        Student student = studentService.requireStudent(req.studentId());
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found"));
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();

        ExaminationAttendance ea = new ExaminationAttendance();
        ea.setExaminationSession(session);
        ea.setStudent(student);
        ea.setSubject(subject);
        ea.setExamDate(req.examDate());
        ea.setAttendanceStatus(req.attendanceStatus());
        ea.setRecordedBy(actor.getUserId());
        return examAttendanceRepository.save(ea).getId();
    }

    private ExaminationSession requireSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXAM_SESSION_NOT_FOUND",
                        "Examination session not found: " + sessionId));
    }

    private SessionResponse toSessionResponse(ExaminationSession s) {
        return new SessionResponse(s.getId(), s.getCollege().getId(), s.getAcademicYear().getId(),
                s.getTitle(), s.getExamType(), s.getStartDate(), s.getEndDate(), s.getStatus());
    }

    private RegistrationResponse toRegResponse(ExamRegistration r) {
        return new RegistrationResponse(r.getId(), r.getExaminationSession().getId(),
                r.getStudent().getId(), r.getStudent().getUsn(),
                r.getSubject().getId(), r.getSubject().getSubjectCode(),
                r.getRegistrationType(), r.isFeePaid(), r.isEligible(), r.getStatus());
    }
}
