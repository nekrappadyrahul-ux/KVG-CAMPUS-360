package edu.kvgce.campus360.backend.staff.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Office;
import edu.kvgce.campus360.backend.institution.repository.OfficeRepository;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.RefreshTokenService;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.dto.ApprovalDecisionRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffTransferRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffTransferResponse;
import edu.kvgce.campus360.backend.staff.entity.ApprovalStatus;
import edu.kvgce.campus360.backend.staff.entity.DepartmentAssignment;
import edu.kvgce.campus360.backend.staff.entity.Designation;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.entity.EmploymentRecord;
import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.StaffTransfer;
import edu.kvgce.campus360.backend.staff.entity.TransferType;
import edu.kvgce.campus360.backend.staff.repository.DepartmentAssignmentRepository;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.staff.repository.EmploymentRecordRepository;
import edu.kvgce.campus360.backend.staff.repository.StaffTransferRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffTransferService {

    private final StaffTransferRepository staffTransferRepository;
    private final StaffService staffService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final OfficeRepository officeRepository;
    private final EmploymentRecordRepository employmentRecordRepository;
    private final DepartmentAssignmentRepository departmentAssignmentRepository;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public StaffTransferService(
            StaffTransferRepository staffTransferRepository,
            StaffService staffService,
            EmployeeRepository employeeRepository,
            DepartmentProgrammeService departmentProgrammeService,
            OfficeRepository officeRepository,
            EmploymentRecordRepository employmentRecordRepository,
            DepartmentAssignmentRepository departmentAssignmentRepository,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.staffTransferRepository = staffTransferRepository;
        this.staffService = staffService;
        this.employeeRepository = employeeRepository;
        this.departmentProgrammeService = departmentProgrammeService;
        this.officeRepository = officeRepository;
        this.employmentRecordRepository = employmentRecordRepository;
        this.departmentAssignmentRepository = departmentAssignmentRepository;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public StaffTransferResponse requestTransfer(Long employeeId, StaffTransferRequest request) {
        Employee emp = staffService.requireEmployee(employeeId);
        if (request.toDepartmentId() != null) {
            Department toDept = departmentProgrammeService.requireDepartment(request.toDepartmentId());
            if (!toDept.getCollege().getId().equals(emp.getCollege().getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Target department belongs to a different college");
            }
        }
        StaffTransfer transfer = new StaffTransfer();
        transfer.setEmployee(emp);
        transfer.setFromDepartmentId(emp.getCurrentDepartment() != null ? emp.getCurrentDepartment().getId() : null);
        transfer.setToDepartmentId(request.toDepartmentId());
        transfer.setFromOfficeId(emp.getCurrentOffice() != null ? emp.getCurrentOffice().getId() : null);
        transfer.setToOfficeId(request.toOfficeId());
        transfer.setTransferType(request.transferType());
        transfer.setEffectiveDate(request.effectiveDate());
        transfer.setReason(request.reason());
        transfer.setApprovalStatus(ApprovalStatus.PENDING);
        transfer.setCreatedBy(scopeSecurityService.requireCurrentUser().getUserId());
        StaffTransfer saved = staffTransferRepository.save(transfer);

        recordAudit("STAFF_TRANSFER_REQUEST", saved.getId(), "PENDING",
                "Requested " + request.transferType() + " for " + emp.getEmployeeCode());
        return toResponse(saved);
    }

    @Transactional
    public StaffTransferResponse approveTransfer(Long transferId, Long toDesignationId, ApprovalDecisionRequest decision) {
        StaffTransfer transfer = staffTransferRepository.findById(transferId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TRANSFER_NOT_FOUND", "Staff transfer not found"));
        if (transfer.getApprovalStatus() != ApprovalStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_APPROVAL_STATE", "Only PENDING transfers can be approved");
        }

        AuthenticatedUser approver = scopeSecurityService.requireCurrentUser();
        Employee emp = transfer.getEmployee();

        // Close open employment records and department assignments without deleting history
        List<EmploymentRecord> history = employmentRecordRepository.findByEmployeeIdOrderByEffectiveFromDescIdDesc(emp.getId());
        for (EmploymentRecord rec : history) {
            if (rec.getEffectiveTo() == null) {
                rec.setEffectiveTo(transfer.getEffectiveDate());
            }
        }
        employmentRecordRepository.saveAll(history);

        if (transfer.getToDepartmentId() != null) {
            List<DepartmentAssignment> activeDAs = departmentAssignmentRepository.findByEmployeeIdAndActiveTrue(emp.getId());
            for (DepartmentAssignment da : activeDAs) {
                da.setActive(false);
                da.setEffectiveTo(transfer.getEffectiveDate());
            }
            departmentAssignmentRepository.saveAll(activeDAs);

            Department targetDept = departmentProgrammeService.requireDepartment(transfer.getToDepartmentId());
            emp.setCurrentDepartment(targetDept);

            DepartmentAssignment newDa = new DepartmentAssignment();
            newDa.setEmployee(emp);
            newDa.setDepartment(targetDept);
            newDa.setAssignmentRole(emp.getCurrentDesignation() != null ? emp.getCurrentDesignation().getTitle() : emp.getStaffCategory().name());
            newDa.setEffectiveFrom(transfer.getEffectiveDate());
            newDa.setActive(true);
            departmentAssignmentRepository.save(newDa);
        }

        if (transfer.getToOfficeId() != null) {
            Office office = officeRepository.findById(transfer.getToOfficeId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OFFICE_NOT_FOUND", "Target office not found"));
            emp.setCurrentOffice(office);
        }

        if (toDesignationId != null) {
            Designation desig = staffService.requireDesignation(toDesignationId);
            emp.setCurrentDesignation(desig);
        }

        if (transfer.getTransferType() == TransferType.RESIGNATION || transfer.getTransferType() == TransferType.RETIREMENT) {
            EmploymentStatus terminalStatus = transfer.getTransferType() == TransferType.RESIGNATION
                    ? EmploymentStatus.RESIGNED : EmploymentStatus.RETIRED;
            emp.setEmploymentStatus(terminalStatus);
            if (emp.getUser() != null) {
                User user = emp.getUser();
                user.setAccountStatus(AccountStatus.DEACTIVATED);
                userRepository.save(user);
                refreshTokenService.revokeAllForUser(user.getId());
            }
        }
        employeeRepository.save(emp);

        if (emp.getCurrentDesignation() != null) {
            EmploymentRecord nextRec = new EmploymentRecord();
            nextRec.setEmployee(emp);
            nextRec.setDesignation(emp.getCurrentDesignation());
            nextRec.setDepartment(emp.getCurrentDepartment());
            nextRec.setOffice(emp.getCurrentOffice());
            nextRec.setEmploymentStatus(emp.getEmploymentStatus().name());
            nextRec.setEffectiveFrom(transfer.getEffectiveDate());
            nextRec.setRemarks(transfer.getTransferType().name() + (decision != null && decision.remarks() != null ? ": " + decision.remarks() : ""));
            nextRec.setCreatedBy(approver.getUserId());
            employmentRecordRepository.save(nextRec);
        }

        transfer.setApprovalStatus(ApprovalStatus.APPROVED);
        transfer.setApprovedBy(approver.getUserId());
        transfer.setApprovedAt(LocalDateTime.now());
        StaffTransfer saved = staffTransferRepository.save(transfer);

        recordAudit("STAFF_TRANSFER_APPROVE", saved.getId(), "APPROVED",
                "Approved " + saved.getTransferType() + " for " + emp.getEmployeeCode());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StaffTransferResponse> listEmployeeTransfers(Long employeeId) {
        return staffTransferRepository.findByEmployeeIdOrderByEffectiveDateDescIdDesc(employeeId)
                .stream().map(this::toResponse).toList();
    }

    private void recordAudit(String action, Long entityId, String status, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, "StaffTransfer",
                String.valueOf(entityId), null, null, reason, status, actor.getUserId(), null, null);
    }

    private StaffTransferResponse toResponse(StaffTransfer st) {
        return new StaffTransferResponse(
                st.getId(),
                st.getEmployee().getId(),
                st.getEmployee().getEmployeeCode(),
                st.getFromDepartmentId(),
                st.getToDepartmentId(),
                st.getFromOfficeId(),
                st.getToOfficeId(),
                st.getTransferType(),
                st.getEffectiveDate(),
                st.getReason(),
                st.getApprovalStatus(),
                st.getApprovedBy(),
                st.getApprovedAt()
        );
    }
}
