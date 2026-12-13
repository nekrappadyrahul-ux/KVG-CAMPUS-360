package edu.kvgce.campus360.backend.staff.controller;

import edu.kvgce.campus360.backend.staff.dto.ApprovalDecisionRequest;
import edu.kvgce.campus360.backend.staff.dto.HodAppointmentRequest;
import edu.kvgce.campus360.backend.staff.dto.HodAppointmentResponse;
import edu.kvgce.campus360.backend.staff.service.HodAppointmentService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/v1/staff/hod-appointments")
public class HodAppointmentController {

    private final HodAppointmentService hodAppointmentService;

    public HodAppointmentController(HodAppointmentService hodAppointmentService) {
        this.hodAppointmentService = hodAppointmentService;
    }

    @PostMapping
    @PreAuthorize("@perm.has('STAFF_MANAGE') or @perm.has('HOD_APPOINT_APPROVE')")
    public ResponseEntity<HodAppointmentResponse> propose(@Valid @RequestBody HodAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hodAppointmentService.proposeAppointment(request));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("@perm.has('HOD_APPOINT_APPROVE')")
    public HodAppointmentResponse approve(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalDecisionRequest decision
    ) {
        return hodAppointmentService.approveAppointment(id, decision);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("@perm.has('HOD_APPOINT_APPROVE')")
    public HodAppointmentResponse reject(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalDecisionRequest decision
    ) {
        return hodAppointmentService.rejectAppointment(id, decision);
    }

    @GetMapping
    @PreAuthorize("@perm.canAccessDepartment(#departmentId)")
    public List<HodAppointmentResponse> history(@RequestParam Long departmentId) {
        return hodAppointmentService.listDepartmentHistory(departmentId);
    }
}
