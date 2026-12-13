package edu.kvgce.campus360.backend.institution.controller;

import edu.kvgce.campus360.backend.institution.dto.DepartmentRequest;
import edu.kvgce.campus360.backend.institution.dto.DepartmentResponse;
import edu.kvgce.campus360.backend.institution.dto.LaboratoryRequest;
import edu.kvgce.campus360.backend.institution.dto.LaboratoryResponse;
import edu.kvgce.campus360.backend.institution.dto.ProgrammeRequest;
import edu.kvgce.campus360.backend.institution.dto.ProgrammeResponse;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/institution")
public class DepartmentProgrammeController {

    private final DepartmentProgrammeService departmentProgrammeService;

    public DepartmentProgrammeController(DepartmentProgrammeService departmentProgrammeService) {
        this.departmentProgrammeService = departmentProgrammeService;
    }

    @GetMapping("/departments")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<DepartmentResponse> listDepartments(
            @RequestParam Long collegeId,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return departmentProgrammeService.listDepartments(collegeId, active, pageable);
    }

    @GetMapping("/departments/{id}")
    @PreAuthorize("@perm.canAccessDepartment(#id)")
    public DepartmentResponse getDepartment(@PathVariable Long id) {
        return departmentProgrammeService.getDepartment(id);
    }

    @PostMapping("/departments")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL')")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentProgrammeService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("@perm.canManageDepartment(#id)")
    public DepartmentResponse updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return departmentProgrammeService.updateDepartment(id, request);
    }

    @PostMapping("/departments/{id}/archive")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL')")
    public DepartmentResponse archiveDepartment(@PathVariable Long id) {
        return departmentProgrammeService.archiveDepartment(id);
    }

    @PostMapping("/departments/{id}/restore")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL')")
    public DepartmentResponse restoreDepartment(@PathVariable Long id) {
        return departmentProgrammeService.restoreDepartment(id);
    }

    @GetMapping("/programmes")
    @PreAuthorize("(#departmentId != null and @perm.canAccessDepartment(#departmentId)) or @perm.canReadCollegeStructure()")
    public Page<ProgrammeResponse> listProgrammes(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return departmentProgrammeService.listProgrammes(collegeId, departmentId, active, pageable);
    }

    @PostMapping("/programmes")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<ProgrammeResponse> createProgramme(@Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentProgrammeService.createProgramme(request));
    }

    @PostMapping("/programmes/{id}/archive")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('COLLEGE_MANAGE')")
    public ProgrammeResponse archiveProgramme(@PathVariable Long id) {
        return departmentProgrammeService.archiveProgramme(id);
    }

    @PostMapping("/programmes/{id}/restore")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('COLLEGE_MANAGE')")
    public ProgrammeResponse restoreProgramme(@PathVariable Long id) {
        return departmentProgrammeService.restoreProgramme(id);
    }

    @GetMapping("/laboratories")
    @PreAuthorize("@perm.canAccessDepartment(#departmentId)")
    public Page<LaboratoryResponse> listLaboratories(
            @RequestParam Long departmentId,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return departmentProgrammeService.listLaboratories(departmentId, pageable);
    }

    @PostMapping("/laboratories")
    @PreAuthorize("@perm.canManageDepartment(#request.departmentId())")
    public ResponseEntity<LaboratoryResponse> createLaboratory(@Valid @RequestBody LaboratoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentProgrammeService.createLaboratory(request));
    }

    @PutMapping("/laboratories/{id}")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public LaboratoryResponse updateLaboratory(@PathVariable Long id, @Valid @RequestBody LaboratoryRequest request) {
        return departmentProgrammeService.updateLaboratory(id, request);
    }
}
