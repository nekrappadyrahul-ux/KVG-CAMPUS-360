package edu.kvgce.campus360.backend.attendance.controller;

import edu.kvgce.campus360.backend.attendance.dto.AttendanceCorrectionRequest;
import edu.kvgce.campus360.backend.attendance.dto.AttendanceCorrectionResponse;
import edu.kvgce.campus360.backend.attendance.dto.ClassSessionResponse;
import edu.kvgce.campus360.backend.attendance.dto.MarkSessionAttendanceRequest;
import edu.kvgce.campus360.backend.attendance.dto.StudentAttendanceSummaryResponse;
import edu.kvgce.campus360.backend.attendance.entity.CorrectionDecision;
import edu.kvgce.campus360.backend.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/sessions")
    @PreAuthorize("@perm.has('ATTENDANCE_MARK') or @perm.has('DEPARTMENT_MANAGE_ALL')")
    public ResponseEntity<ClassSessionResponse> markSession(@Valid @RequestBody MarkSessionAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.markSessionAttendance(request));
    }

    @PostMapping("/corrections")
    @PreAuthorize("@perm.has('ATTENDANCE_MARK') or @perm.has('ATTENDANCE_CORRECT_APPROVE')")
    public ResponseEntity<AttendanceCorrectionResponse> requestCorrection(@Valid @RequestBody AttendanceCorrectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.requestCorrection(request));
    }

    @PostMapping("/corrections/{id}/decide")
    @PreAuthorize("@perm.has('ATTENDANCE_CORRECT_APPROVE')")
    public AttendanceCorrectionResponse decideCorrection(
            @PathVariable Long id,
            @RequestParam CorrectionDecision decision,
            @RequestParam(required = false) String remarks
    ) {
        return attendanceService.decideCorrection(id, decision, remarks);
    }

    @GetMapping("/students/{studentId}/summary")
    @PreAuthorize("isAuthenticated()")
    public StudentAttendanceSummaryResponse studentSummary(
            @PathVariable Long studentId,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) BigDecimal thresholdPercent
    ) {
        return attendanceService.getStudentSummary(studentId, semesterId, thresholdPercent);
    }
}
