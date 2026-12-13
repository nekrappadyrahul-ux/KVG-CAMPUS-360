package edu.kvgce.campus360.backend.examination.controller;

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
import edu.kvgce.campus360.backend.examination.service.ExaminationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/api/v1/examinations")
public class ExaminationController {

    private final ExaminationService service;

    public ExaminationController(ExaminationService service) {
        this.service = service;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public SessionResponse createSession(@Valid @RequestBody CreateSessionRequest req) {
        return service.createSession(req);
    }

    @GetMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public List<SessionResponse> listSessions(@RequestParam Long collegeId) {
        return service.listSessions(collegeId);
    }

    @PostMapping("/centres")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public Map<String, Long> createCentre(@Valid @RequestBody CreateCentreRequest req) {
        return Map.of("id", service.createCentre(req));
    }

    @PostMapping("/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public Map<String, Long> createRoom(@Valid @RequestBody CreateExamRoomRequest req) {
        return Map.of("id", service.createExamRoom(req));
    }

    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE') or @perm.has('STUDENT_READ_OWN')")
    public RegistrationResponse register(@Valid @RequestBody RegisterExamRequest req) {
        return service.registerStudent(req);
    }

    @PostMapping("/registrations/{registrationId}/approve")
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public RegistrationResponse approveRegistration(@PathVariable Long registrationId) {
        return service.approveRegistration(registrationId);
    }

    @PostMapping("/seating")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public Map<String, Long> allocateSeat(@Valid @RequestBody AllocateSeatRequest req) {
        return Map.of("id", service.allocateSeat(req));
    }

    @PostMapping("/invigilators")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public Map<String, Long> assignInvigilator(@Valid @RequestBody AssignInvigilatorRequest req) {
        return Map.of("id", service.assignInvigilator(req));
    }

    @PostMapping("/sessions/{sessionId}/students/{studentId}/hall-ticket")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public HallTicketResponse issueHallTicket(@PathVariable Long sessionId, @PathVariable Long studentId) {
        return service.issueHallTicket(sessionId, studentId);
    }

    @GetMapping("/students/{studentId}/hall-tickets")
    @PreAuthorize("isAuthenticated()")
    public List<HallTicketResponse> getStudentHallTickets(@PathVariable Long studentId) {
        return service.getStudentHallTickets(studentId);
    }

    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('EXAM_MANAGE')")
    public Map<String, Long> recordAttendance(@Valid @RequestBody ExamAttendanceRequest req) {
        return Map.of("id", service.recordExamAttendance(req));
    }
}
