package edu.kvgce.campus360.backend.staff.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.dto.ApprovalDecisionRequest;
import edu.kvgce.campus360.backend.staff.dto.HodAppointmentRequest;
import edu.kvgce.campus360.backend.staff.dto.HodAppointmentResponse;
import edu.kvgce.campus360.backend.staff.entity.DepartmentAssignment;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.entity.HodAppointment;
import edu.kvgce.campus360.backend.staff.entity.HodApprovalStatus;
import edu.kvgce.campus360.backend.staff.repository.DepartmentAssignmentRepository;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.staff.repository.HodAppointmentRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HodAppointmentService {

    private final HodAppointmentRepository hodAppointmentRepository;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final StaffService staffService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentAssignmentRepository departmentAssignmentRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;
    private final EntityManager entityManager;

    public HodAppointmentService(
            HodAppointmentRepository hodAppointmentRepository,
            DepartmentProgrammeService departmentProgrammeService,
            StaffService staffService,
            EmployeeRepository employeeRepository,
            DepartmentAssignmentRepository departmentAssignmentRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService,
            EntityManager entityManager
    ) {
        this.hodAppointmentRepository = hodAppointmentRepository;
        this.departmentProgrammeService = departmentProgrammeService;
        this.staffService = staffService;
        this.employeeRepository = employeeRepository;
        this.departmentAssignmentRepository = departmentAssignmentRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
        this.entityManager = entityManager;
    }

    @Transactional
    public HodAppointmentResponse proposeAppointment(HodAppointmentRequest request) {
        Department dept = departmentProgrammeService.requireDepartment(request.departmentId());
        Employee emp = staffService.requireEmployee(request.employeeId());
        if (!dept.getCollege().getId().equals(emp.getCollege().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Employee and department belong to different colleges");
        }
        HodAppointment appt = new HodAppointment();
        appt.setDepartment(dept);
        appt.setEmployee(emp);
        appt.setEffectiveFrom(request.effectiveFrom());
        appt.setActive(false); // Remains inactive until formally approved
        appt.setApprovalStatus(HodApprovalStatus.PENDING);
        appt.setRemarks(request.remarks());
        appt.setCreatedBy(scopeSecurityService.requireCurrentUser().getUserId());
        HodAppointment saved = hodAppointmentRepository.save(appt);

        recordAudit("HOD_APPOINTMENT_PROPOSE", saved.getId(), "PENDING",
                "Proposed " + emp.getEmployeeCode() + " as HOD of " + dept.getCode());
        return toResponse(saved);
    }

    @Transactional
    public HodAppointmentResponse approveAppointment(Long appointmentId, ApprovalDecisionRequest decision) {
        HodAppointment appt = hodAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOD_APPOINTMENT_NOT_FOUND", "HOD appointment not found"));
        if (appt.getApprovalStatus() != HodApprovalStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_APPROVAL_STATE", "Only PENDING HOD appointments can be approved");
        }

        Department dept = appt.getDepartment();
        Employee newHod = appt.getEmployee();
        AuthenticatedUser approver = scopeSecurityService.requireCurrentUser();

        // 1. Close previous active HOD appointment & flush so uk_one_active_hod_per_dept clears
        hodAppointmentRepository.findByDepartmentIdAndActiveTrue(dept.getId()).ifPresent(prev -> {
            prev.setActive(false);
            prev.setApprovalStatus(HodApprovalStatus.ENDED);
            prev.setEffectiveTo(appt.getEffectiveFrom());
            hodAppointmentRepository.save(prev);
        });
        entityManager.flush();

        // 2. Revoke previous HOD role permissions for this department
        List<UserRole> oldHodRoles = userRoleRepository.findByRoleCodeAndDepartmentIdAndActiveTrue("HOD", dept.getId());
        for (UserRole ur : oldHodRoles) {
            ur.setActive(false);
            ur.setEffectiveTo(LocalDate.now());
        }
        userRoleRepository.saveAll(oldHodRoles);

        // 3. Activate new HOD appointment
        appt.setActive(true);
        appt.setApprovalStatus(HodApprovalStatus.APPROVED);
        appt.setApprovedBy(approver.getUserId());
        appt.setApprovedAt(LocalDateTime.now());
        if (decision != null && decision.remarks() != null && !decision.remarks().isBlank()) {
            appt.setRemarks(decision.remarks());
        }
        HodAppointment saved = hodAppointmentRepository.save(appt);

        // 4. Sync employee current department & grant HOD permission role
        if (newHod.getCurrentDepartment() == null || !newHod.getCurrentDepartment().getId().equals(dept.getId())) {
            newHod.setCurrentDepartment(dept);
            employeeRepository.save(newHod);
        }
        DepartmentAssignment da = new DepartmentAssignment();
        da.setEmployee(newHod);
        da.setDepartment(dept);
        da.setAssignmentRole("HOD");
        da.setEffectiveFrom(appt.getEffectiveFrom());
        da.setActive(true);
        departmentAssignmentRepository.save(da);

        if (newHod.getUser() != null) {
            Role hodRole = roleRepository.findByCode("HOD")
                    .orElseThrow(() -> new IllegalStateException("HOD role missing"));
            UserRole newRole = new UserRole();
            newRole.setUser(newHod.getUser());
            newRole.setRole(hodRole);
            newRole.setCollegeId(dept.getCollege().getId());
            newRole.setDepartmentId(dept.getId());
            newRole.setEffectiveFrom(appt.getEffectiveFrom());
            newRole.setActive(true);
            newRole.setAssignedBy(approver.getUserId());
            userRoleRepository.save(newRole);
        }

        recordAudit("HOD_APPOINTMENT_APPROVE", saved.getId(), "APPROVED",
                "Approved " + newHod.getEmployeeCode() + " as HOD of " + dept.getCode());
        return toResponse(saved);
    }

    @Transactional
    public HodAppointmentResponse rejectAppointment(Long appointmentId, ApprovalDecisionRequest decision) {
        HodAppointment appt = hodAppointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOD_APPOINTMENT_NOT_FOUND", "HOD appointment not found"));
        if (appt.getApprovalStatus() != HodApprovalStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_APPROVAL_STATE", "Only PENDING HOD appointments can be rejected");
        }
        AuthenticatedUser approver = scopeSecurityService.requireCurrentUser();
        appt.setActive(false);
        appt.setApprovalStatus(HodApprovalStatus.REJECTED);
        appt.setApprovedBy(approver.getUserId());
        appt.setApprovedAt(LocalDateTime.now());
        if (decision != null && decision.remarks() != null) {
            appt.setRemarks(decision.remarks());
        }
        HodAppointment saved = hodAppointmentRepository.save(appt);
        recordAudit("HOD_APPOINTMENT_REJECT", saved.getId(), "REJECTED",
                "Rejected HOD appointment for " + appt.getEmployee().getEmployeeCode());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<HodAppointmentResponse> listDepartmentHistory(Long departmentId) {
        return hodAppointmentRepository.findByDepartmentIdOrderByEffectiveFromDescIdDesc(departmentId)
                .stream().map(this::toResponse).toList();
    }

    private void recordAudit(String action, Long entityId, String status, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, "HodAppointment",
                String.valueOf(entityId), null, null, reason, status, actor.getUserId(), null, null);
    }

    private HodAppointmentResponse toResponse(HodAppointment h) {
        return new HodAppointmentResponse(
                h.getId(),
                h.getDepartment().getId(),
                h.getDepartment().getCode(),
                h.getEmployee().getId(),
                h.getEmployee().getEmployeeCode(),
                h.getEmployee().getFullName(),
                h.getEffectiveFrom(),
                h.getEffectiveTo(),
                h.isActive(),
                h.getApprovalStatus(),
                h.getApprovedBy(),
                h.getApprovedAt(),
                h.getRemarks()
        );
    }
}
