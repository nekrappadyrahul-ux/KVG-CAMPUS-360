package edu.kvgce.campus360.backend.staff.controller;

import edu.kvgce.campus360.backend.staff.dto.ApprovalDecisionRequest;
import edu.kvgce.campus360.backend.staff.dto.DesignationRequest;
import edu.kvgce.campus360.backend.staff.dto.DesignationResponse;
import edu.kvgce.campus360.backend.staff.dto.EmploymentRecordResponse;
import edu.kvgce.campus360.backend.staff.dto.ReportingNodeResponse;
import edu.kvgce.campus360.backend.staff.dto.ReportingRelationshipRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffOnboardRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffResponse;
import edu.kvgce.campus360.backend.staff.dto.StaffStatusChangeRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffTransferRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffTransferResponse;
import edu.kvgce.campus360.backend.staff.dto.StaffUpdateRequest;
import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import edu.kvgce.campus360.backend.staff.service.StaffExportService;
import edu.kvgce.campus360.backend.staff.service.StaffService;
import edu.kvgce.campus360.backend.staff.service.StaffTransferService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/staff")
public class StaffController {

    private final StaffService staffService;
    private final StaffTransferService staffTransferService;
    private final StaffExportService staffExportService;

    public StaffController(
            StaffService staffService,
            StaffTransferService staffTransferService,
            StaffExportService staffExportService
    ) {
        this.staffService = staffService;
        this.staffTransferService = staffTransferService;
        this.staffExportService = staffExportService;
    }

    @PostMapping("/designations")
    @PreAuthorize("@perm.has('STAFF_MANAGE')")
    public ResponseEntity<DesignationResponse> createDesignation(@Valid @RequestBody DesignationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(staffService.createDesignation(request));
    }

    @GetMapping("/designations")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public List<DesignationResponse> listDesignations(@RequestParam Long collegeId) {
        return staffService.listDesignations(collegeId);
    }

    @PostMapping
    @PreAuthorize("@perm.has('STAFF_MANAGE')")
    public ResponseEntity<StaffResponse> onboardStaff(@Valid @RequestBody StaffOnboardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(staffService.onboardStaff(request));
    }

    @GetMapping
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public Page<StaffResponse> searchDirectory(
            @RequestParam Long collegeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) EmploymentStatus employmentStatus,
            @RequestParam(required = false) String query,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return staffService.searchDirectory(
                collegeId, departmentId, designationId, employmentType, employmentStatus, query, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public StaffResponse getStaff(@PathVariable Long id) {
        return staffService.getStaff(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('STAFF_MANAGE') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public StaffResponse updateStaff(@PathVariable Long id, @Valid @RequestBody StaffUpdateRequest request) {
        return staffService.updateStaff(id, request);
    }

    @PostMapping("/{id}/reporting-manager")
    @PreAuthorize("@perm.has('STAFF_MANAGE')")
    public StaffResponse assignReportingManager(
            @PathVariable Long id,
            @Valid @RequestBody ReportingRelationshipRequest request
    ) {
        return staffService.assignReportingRelationship(id, request);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("@perm.has('STAFF_MANAGE')")
    public StaffResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StaffStatusChangeRequest request
    ) {
        return staffService.updateEmploymentStatus(id, request);
    }

    @GetMapping("/{id}/service-history")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public List<EmploymentRecordResponse> getServiceHistory(@PathVariable Long id) {
        return staffService.getServiceHistory(id);
    }

    @GetMapping("/hierarchy")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public List<ReportingNodeResponse> getOrgHierarchy(@RequestParam Long collegeId) {
        return staffService.getOrgHierarchy(collegeId);
    }

    @PostMapping("/{id}/transfers")
    @PreAuthorize("@perm.has('STAFF_MANAGE') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public ResponseEntity<StaffTransferResponse> requestTransfer(
            @PathVariable Long id,
            @Valid @RequestBody StaffTransferRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(staffTransferService.requestTransfer(id, request));
    }

    @PostMapping("/transfers/{transferId}/approve")
    @PreAuthorize("@perm.has('STAFF_MANAGE')")
    public StaffTransferResponse approveTransfer(
            @PathVariable Long transferId,
            @RequestParam(required = false) Long toDesignationId,
            @RequestBody(required = false) ApprovalDecisionRequest decision
    ) {
        return staffTransferService.approveTransfer(transferId, toDesignationId, decision);
    }

    @GetMapping("/{id}/transfers")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public List<StaffTransferResponse> listTransfers(@PathVariable Long id) {
        return staffTransferService.listEmployeeTransfers(id);
    }

    @GetMapping("/export/excel")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public ResponseEntity<byte[]> exportDirectoryExcel(@RequestParam Long collegeId) throws IOException {
        List<StaffResponse> staff = staffService.searchDirectory(
                collegeId, null, null, null, null, null, Pageable.unpaged()).getContent();
        byte[] bytes = staffExportService.exportDirectoryExcel(staff);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"staff-directory.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/{id}/service-history/pdf")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('STAFF_READ_DEPARTMENT')")
    public ResponseEntity<byte[]> exportServiceHistoryPdf(@PathVariable Long id) {
        StaffResponse staff = staffService.getStaff(id);
        List<EmploymentRecordResponse> history = staffService.getServiceHistory(id);
        byte[] pdf = staffExportService.exportServiceHistoryPdf(staff, history);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"service-history-" + staff.employeeCode() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
