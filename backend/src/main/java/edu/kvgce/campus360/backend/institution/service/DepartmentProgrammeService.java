package edu.kvgce.campus360.backend.institution.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.dto.DepartmentRequest;
import edu.kvgce.campus360.backend.institution.dto.DepartmentResponse;
import edu.kvgce.campus360.backend.institution.dto.LaboratoryRequest;
import edu.kvgce.campus360.backend.institution.dto.LaboratoryResponse;
import edu.kvgce.campus360.backend.institution.dto.ProgrammeRequest;
import edu.kvgce.campus360.backend.institution.dto.ProgrammeResponse;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Laboratory;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.repository.DepartmentRepository;
import edu.kvgce.campus360.backend.institution.repository.LaboratoryRepository;
import edu.kvgce.campus360.backend.institution.repository.ProgrammeRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentProgrammeService {

    private final DepartmentRepository departmentRepository;
    private final ProgrammeRepository programmeRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final CollegeStructureService collegeStructureService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public DepartmentProgrammeService(
            DepartmentRepository departmentRepository,
            ProgrammeRepository programmeRepository,
            LaboratoryRepository laboratoryRepository,
            CollegeStructureService collegeStructureService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.departmentRepository = departmentRepository;
        this.programmeRepository = programmeRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.collegeStructureService = collegeStructureService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<DepartmentResponse> listDepartments(Long collegeId, Boolean active, Pageable pageable) {
        Page<Department> page = active == null
                ? departmentRepository.findByCollegeId(collegeId, pageable)
                : departmentRepository.findByCollegeIdAndActive(collegeId, active, pageable);
        return page.map(this::toDepartmentResponse);
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(Long id) {
        return toDepartmentResponse(requireDepartment(id));
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        String code = request.code().trim().toUpperCase();
        if (departmentRepository.existsByCollegeIdAndCodeIgnoreCase(college.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DEPARTMENT_CODE", "Department code already exists in college: " + code);
        }
        Department dept = new Department();
        dept.setCollege(college);
        dept.setCode(code);
        dept.setName(request.name().trim());
        dept.setDepartmentType(request.departmentType());
        dept.setActive(true);
        Department saved = departmentRepository.save(dept);
        recordAudit("DEPARTMENT_CREATE", "Department", saved.getId(), "Created department " + saved.getCode());
        return toDepartmentResponse(saved);
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department dept = requireDepartment(id);
        if (!scopeSecurityService.canManageDepartment(dept.getId())) {
            throw new AccessDeniedException("Not authorized to manage department " + dept.getId());
        }
        if (!dept.getCollege().getId().equals(request.collegeId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DEPARTMENT_COLLEGE_IMMUTABLE", "Cannot reassign department to a different college");
        }
        String code = request.code().trim().toUpperCase();
        if (!dept.getCode().equalsIgnoreCase(code)
                && departmentRepository.existsByCollegeIdAndCodeIgnoreCase(dept.getCollege().getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DEPARTMENT_CODE", "Department code already exists in college: " + code);
        }
        dept.setCode(code);
        dept.setName(request.name().trim());
        dept.setDepartmentType(request.departmentType());
        Department saved = departmentRepository.save(dept);
        recordAudit("DEPARTMENT_UPDATE", "Department", saved.getId(), "Updated department " + saved.getCode());
        return toDepartmentResponse(saved);
    }

    @Transactional
    public DepartmentResponse archiveDepartment(Long id) {
        Department dept = requireDepartment(id);
        if (!dept.isActive()) {
            return toDepartmentResponse(dept);
        }
        dept.setActive(false);
        dept.setArchivedAt(LocalDateTime.now());
        Department saved = departmentRepository.save(dept);
        recordAudit("DEPARTMENT_ARCHIVE", "Department", saved.getId(), "Archived department " + saved.getCode());
        return toDepartmentResponse(saved);
    }

    @Transactional
    public DepartmentResponse restoreDepartment(Long id) {
        Department dept = requireDepartment(id);
        dept.setActive(true);
        dept.setArchivedAt(null);
        Department saved = departmentRepository.save(dept);
        recordAudit("DEPARTMENT_RESTORE", "Department", saved.getId(), "Restored department " + saved.getCode());
        return toDepartmentResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ProgrammeResponse> listProgrammes(Long collegeId, Long departmentId, Boolean active, Pageable pageable) {
        if (departmentId != null) {
            return programmeRepository.findByDepartmentId(departmentId, pageable).map(this::toProgrammeResponse);
        }
        Page<Programme> page = active == null
                ? programmeRepository.findByCollegeId(collegeId, pageable)
                : programmeRepository.findByCollegeIdAndActive(collegeId, active, pageable);
        return page.map(this::toProgrammeResponse);
    }

    @Transactional
    public ProgrammeResponse createProgramme(ProgrammeRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        Department dept = requireDepartment(request.departmentId());
        if (!dept.getCollege().getId().equals(college.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DEPARTMENT_COLLEGE_MISMATCH", "Department does not belong to college");
        }
        String code = request.code().trim().toUpperCase();
        if (programmeRepository.existsByCollegeIdAndCodeIgnoreCase(college.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_PROGRAMME_CODE", "Programme code already exists in college: " + code);
        }
        Programme prog = new Programme();
        prog.setCollege(college);
        prog.setDepartment(dept);
        prog.setCode(code);
        prog.setName(request.name().trim());
        prog.setLevel(request.level());
        prog.setDurationYears(request.durationYears());
        prog.setTotalSemesters(request.totalSemesters());
        prog.setIntakeCapacity(request.intakeCapacity());
        prog.setActive(true);
        Programme saved = programmeRepository.save(prog);
        recordAudit("PROGRAMME_CREATE", "Programme", saved.getId(), "Created programme " + saved.getCode());
        return toProgrammeResponse(saved);
    }

    @Transactional
    public ProgrammeResponse archiveProgramme(Long id) {
        Programme prog = requireProgramme(id);
        prog.setActive(false);
        Programme saved = programmeRepository.save(prog);
        recordAudit("PROGRAMME_ARCHIVE", "Programme", saved.getId(), "Archived programme " + saved.getCode());
        return toProgrammeResponse(saved);
    }

    @Transactional
    public ProgrammeResponse restoreProgramme(Long id) {
        Programme prog = requireProgramme(id);
        prog.setActive(true);
        Programme saved = programmeRepository.save(prog);
        recordAudit("PROGRAMME_RESTORE", "Programme", saved.getId(), "Restored programme " + saved.getCode());
        return toProgrammeResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<LaboratoryResponse> listLaboratories(Long departmentId, Pageable pageable) {
        return laboratoryRepository.findByDepartmentId(departmentId, pageable).map(this::toLaboratoryResponse);
    }

    @Transactional
    public LaboratoryResponse createLaboratory(LaboratoryRequest request) {
        Department dept = requireDepartment(request.departmentId());
        if (!scopeSecurityService.canManageDepartment(dept.getId())) {
            throw new AccessDeniedException("Not authorized to manage laboratories in department " + dept.getId());
        }
        String code = request.code().trim().toUpperCase();
        if (laboratoryRepository.existsByDepartmentIdAndCodeIgnoreCase(dept.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_LAB_CODE", "Laboratory code already exists in department: " + code);
        }
        Laboratory lab = new Laboratory();
        lab.setDepartment(dept);
        lab.setCode(code);
        lab.setName(request.name().trim());
        lab.setBuildingRoom(request.buildingRoom());
        lab.setCapacity(request.capacity());
        lab.setActive(true);
        Laboratory saved = laboratoryRepository.save(lab);
        recordAudit("LABORATORY_CREATE", "Laboratory", saved.getId(), "Created laboratory " + saved.getCode());
        return toLaboratoryResponse(saved);
    }

    @Transactional
    public LaboratoryResponse updateLaboratory(Long id, LaboratoryRequest request) {
        Laboratory lab = laboratoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LABORATORY_NOT_FOUND", "Laboratory not found: " + id));
        if (!scopeSecurityService.canManageDepartment(lab.getDepartment().getId())) {
            throw new AccessDeniedException("Not authorized to manage laboratories in department " + lab.getDepartment().getId());
        }
        if (!lab.getDepartment().getId().equals(request.departmentId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LAB_DEPARTMENT_IMMUTABLE", "Cannot move laboratory across departments via update");
        }
        String code = request.code().trim().toUpperCase();
        if (!lab.getCode().equalsIgnoreCase(code)
                && laboratoryRepository.existsByDepartmentIdAndCodeIgnoreCase(lab.getDepartment().getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_LAB_CODE", "Laboratory code already exists in department: " + code);
        }
        lab.setCode(code);
        lab.setName(request.name().trim());
        lab.setBuildingRoom(request.buildingRoom());
        lab.setCapacity(request.capacity());
        Laboratory saved = laboratoryRepository.save(lab);
        recordAudit("LABORATORY_UPDATE", "Laboratory", saved.getId(), "Updated laboratory " + saved.getCode());
        return toLaboratoryResponse(saved);
    }

    public Department requireDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DEPARTMENT_NOT_FOUND", "Department not found: " + id));
    }

    public Programme requireProgramme(Long id) {
        return programmeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROGRAMME_NOT_FOUND", "Programme not found: " + id));
    }

    private void recordAudit(String action, String entityType, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, entityType,
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }

    private DepartmentResponse toDepartmentResponse(Department d) {
        return new DepartmentResponse(d.getId(), d.getCollege().getId(), d.getCode(), d.getName(),
                d.getDepartmentType(), d.isActive(), d.getArchivedAt());
    }

    private ProgrammeResponse toProgrammeResponse(Programme p) {
        return new ProgrammeResponse(p.getId(), p.getCollege().getId(), p.getDepartment().getId(),
                p.getDepartment().getCode(), p.getCode(), p.getName(), p.getLevel(),
                p.getDurationYears(), p.getTotalSemesters(), p.getIntakeCapacity(), p.isActive());
    }

    private LaboratoryResponse toLaboratoryResponse(Laboratory l) {
        return new LaboratoryResponse(l.getId(), l.getDepartment().getId(), l.getDepartment().getCode(),
                l.getCode(), l.getName(), l.getBuildingRoom(), l.getCapacity(), l.isActive());
    }
}
