package edu.kvgce.campus360.backend.staff.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Office;
import edu.kvgce.campus360.backend.institution.repository.OfficeRepository;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.ScopeType;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.RefreshTokenService;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.dto.DesignationRequest;
import edu.kvgce.campus360.backend.staff.dto.DesignationResponse;
import edu.kvgce.campus360.backend.staff.dto.EmploymentRecordResponse;
import edu.kvgce.campus360.backend.staff.dto.ReportingNodeResponse;
import edu.kvgce.campus360.backend.staff.dto.ReportingRelationshipRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffOnboardRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffResponse;
import edu.kvgce.campus360.backend.staff.dto.StaffStatusChangeRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffUpdateRequest;
import edu.kvgce.campus360.backend.staff.entity.DepartmentAssignment;
import edu.kvgce.campus360.backend.staff.entity.Designation;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.entity.EmploymentRecord;
import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import edu.kvgce.campus360.backend.staff.entity.RelationshipType;
import edu.kvgce.campus360.backend.staff.entity.ReportingRelationship;
import edu.kvgce.campus360.backend.staff.entity.StaffProfile;
import edu.kvgce.campus360.backend.staff.repository.DepartmentAssignmentRepository;
import edu.kvgce.campus360.backend.staff.repository.DesignationRepository;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.staff.repository.EmploymentRecordRepository;
import edu.kvgce.campus360.backend.staff.repository.ReportingRelationshipRepository;
import edu.kvgce.campus360.backend.staff.repository.StaffProfileRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffService {

    private static final Set<String> WORKFLOW_ONLY_ROLES = Set.of("SUPER_ADMIN", "PRINCIPAL", "HOD");

    private final DesignationRepository designationRepository;
    private final EmployeeRepository employeeRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final EmploymentRecordRepository employmentRecordRepository;
    private final ReportingRelationshipRepository reportingRelationshipRepository;
    private final DepartmentAssignmentRepository departmentAssignmentRepository;
    private final OfficeRepository officeRepository;
    private final CollegeStructureService collegeStructureService;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public StaffService(
            DesignationRepository designationRepository,
            EmployeeRepository employeeRepository,
            StaffProfileRepository staffProfileRepository,
            EmploymentRecordRepository employmentRecordRepository,
            ReportingRelationshipRepository reportingRelationshipRepository,
            DepartmentAssignmentRepository departmentAssignmentRepository,
            OfficeRepository officeRepository,
            CollegeStructureService collegeStructureService,
            DepartmentProgrammeService departmentProgrammeService,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.designationRepository = designationRepository;
        this.employeeRepository = employeeRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.employmentRecordRepository = employmentRecordRepository;
        this.reportingRelationshipRepository = reportingRelationshipRepository;
        this.departmentAssignmentRepository = departmentAssignmentRepository;
        this.officeRepository = officeRepository;
        this.collegeStructureService = collegeStructureService;
        this.departmentProgrammeService = departmentProgrammeService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public DesignationResponse createDesignation(DesignationRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        String code = request.code().trim().toUpperCase();
        if (designationRepository.existsByCollegeIdAndCodeIgnoreCase(college.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DESIGNATION", "Designation code already exists: " + code);
        }
        Designation d = new Designation();
        d.setCollege(college);
        d.setCode(code);
        d.setTitle(request.title().trim());
        d.setStaffCategory(request.staffCategory());
        d.setHierarchyRank(request.hierarchyRank());
        Designation saved = designationRepository.save(d);
        recordAudit("DESIGNATION_CREATE", "Designation", saved.getId(), "Created designation " + saved.getCode());
        return toDesignationResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DesignationResponse> listDesignations(Long collegeId) {
        return designationRepository.findByCollegeIdOrderByHierarchyRankAsc(collegeId).stream()
                .map(this::toDesignationResponse)
                .toList();
    }

    @Transactional
    public StaffResponse onboardStaff(StaffOnboardRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        Department dept = request.departmentId() != null ? departmentProgrammeService.requireDepartment(request.departmentId()) : null;
        if (dept != null && !dept.getCollege().getId().equals(college.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DEPARTMENT_COLLEGE_MISMATCH", "Department does not belong to target college");
        }
        Office office = request.officeId() != null
                ? officeRepository.findById(request.officeId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OFFICE_NOT_FOUND", "Office not found"))
                : null;
        if (office != null && !office.getCollege().getId().equals(college.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OFFICE_COLLEGE_MISMATCH", "Office does not belong to target college");
        }
        Designation designation = request.designationId() != null ? requireDesignation(request.designationId()) : null;
        if (designation != null && !designation.getCollege().getId().equals(college.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DESIGNATION_COLLEGE_MISMATCH", "Designation does not belong to target college");
        }

        String empCode = resolveEmployeeCode(college, request);
        if (employeeRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMPLOYEE_CODE", "Employee code already exists: " + empCode);
        }

        User user = null;
        if (request.createLoginAccount()) {
            user = provisionStaffUser(request, college.getId(), dept != null ? dept.getId() : null, office != null ? office.getId() : null);
        }

        Employee emp = new Employee();
        emp.setUser(user);
        emp.setCollege(college);
        emp.setEmployeeCode(empCode);
        emp.setFullName(request.fullName().trim());
        emp.setGender(request.gender());
        emp.setOfficialEmail(request.officialEmail().trim().toLowerCase());
        emp.setPersonalPhone(request.personalPhone());
        emp.setEmergencyContact(request.emergencyContact());
        emp.setJoiningDate(request.joiningDate());
        emp.setEmploymentType(request.employmentType());
        emp.setStaffCategory(request.staffCategory());
        emp.setEmploymentStatus(EmploymentStatus.ACTIVE);
        emp.setCurrentDesignation(designation);
        emp.setCurrentDepartment(dept);
        emp.setCurrentOffice(office);
        Employee saved = employeeRepository.save(emp);

        StaffProfile profile = new StaffProfile();
        profile.setEmployee(saved);
        profile.setQualification(request.qualification());
        profile.setSpecialization(request.specialization());
        profile.setYearsOfExperience(request.yearsOfExperience());
        profile.setAddressLine(request.addressLine());
        staffProfileRepository.save(profile);

        if (designation != null) {
            EmploymentRecord rec = new EmploymentRecord();
            rec.setEmployee(saved);
            rec.setDesignation(designation);
            rec.setDepartment(dept);
            rec.setOffice(office);
            rec.setEmploymentStatus(EmploymentStatus.ACTIVE.name());
            rec.setEffectiveFrom(request.joiningDate());
            rec.setRemarks("Initial onboarding");
            rec.setCreatedBy(scopeSecurityService.requireCurrentUser().getUserId());
            employmentRecordRepository.save(rec);
        }

        if (dept != null) {
            DepartmentAssignment da = new DepartmentAssignment();
            da.setEmployee(saved);
            da.setDepartment(dept);
            da.setAssignmentRole(designation != null ? designation.getTitle() : request.staffCategory().name());
            da.setEffectiveFrom(request.joiningDate());
            da.setActive(true);
            departmentAssignmentRepository.save(da);
        }

        if (request.reportingManagerEmployeeId() != null) {
            assignReportingRelationship(saved.getId(), new ReportingRelationshipRequest(
                    request.reportingManagerEmployeeId(), RelationshipType.PRIMARY, request.joiningDate()));
        }

        recordAudit("STAFF_ONBOARD", "Employee", saved.getId(), "Onboarded employee " + saved.getEmployeeCode());
        return toStaffResponse(saved);
    }

    @Transactional
    public StaffResponse updateStaff(Long employeeId, StaffUpdateRequest request) {
        Employee emp = requireEmployee(employeeId);
        enforceDepartmentWriteAccess(emp);

        Designation designation = request.designationId() != null ? requireDesignation(request.designationId()) : null;
        Office office = request.officeId() != null
                ? officeRepository.findById(request.officeId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OFFICE_NOT_FOUND", "Office not found"))
                : null;

        emp.setFullName(request.fullName().trim());
        emp.setGender(request.gender());
        emp.setOfficialEmail(request.officialEmail().trim().toLowerCase());
        emp.setPersonalPhone(request.personalPhone());
        emp.setEmergencyContact(request.emergencyContact());
        emp.setEmploymentType(request.employmentType());
        emp.setStaffCategory(request.staffCategory());
        emp.setCurrentDesignation(designation);
        emp.setCurrentOffice(office);
        Employee saved = employeeRepository.save(emp);

        StaffProfile profile = staffProfileRepository.findById(saved.getId()).orElseGet(() -> {
            StaffProfile p = new StaffProfile();
            p.setEmployee(saved);
            return p;
        });
        profile.setQualification(request.qualification());
        profile.setSpecialization(request.specialization());
        profile.setYearsOfExperience(request.yearsOfExperience());
        profile.setAddressLine(request.addressLine());
        staffProfileRepository.save(profile);

        recordAudit("STAFF_UPDATE", "Employee", saved.getId(), "Updated profile for " + saved.getEmployeeCode());
        return toStaffResponse(saved);
    }

    @Transactional
    public StaffResponse assignReportingRelationship(Long employeeId, ReportingRelationshipRequest request) {
        if (employeeId.equals(request.managerEmployeeId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_REPORTING_INVALID", "Employee cannot report to themselves");
        }
        Employee emp = requireEmployee(employeeId);
        Employee manager = requireEmployee(request.managerEmployeeId());
        if (!emp.getCollege().getId().equals(manager.getCollege().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Reporting manager must belong to same college");
        }
        // Prevent 2-node direct cycle
        boolean managerReportsToEmployee = reportingRelationshipRepository.findByEmployeeIdAndActiveTrue(manager.getId())
                .stream().anyMatch(rr -> rr.getManager().getId().equals(emp.getId()));
        if (managerReportsToEmployee) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "REPORTING_CYCLE_DETECTED", "Circular reporting relationship detected");
        }

        List<ReportingRelationship> existing = reportingRelationshipRepository
                .findByEmployeeIdAndRelationshipTypeAndActiveTrue(emp.getId(), request.relationshipType());
        for (ReportingRelationship rr : existing) {
            rr.setActive(false);
            rr.setEffectiveTo(request.effectiveFrom());
        }
        reportingRelationshipRepository.saveAll(existing);

        ReportingRelationship created = new ReportingRelationship();
        created.setEmployee(emp);
        created.setManager(manager);
        created.setRelationshipType(request.relationshipType());
        created.setEffectiveFrom(request.effectiveFrom());
        created.setActive(true);
        created.setCreatedBy(scopeSecurityService.requireCurrentUser().getUserId());
        reportingRelationshipRepository.save(created);

        recordAudit("STAFF_REPORTING_CHANGE", "Employee", emp.getId(),
                "Assigned " + request.relationshipType() + " reporting manager " + manager.getEmployeeCode());
        return toStaffResponse(emp);
    }

    @Transactional
    public StaffResponse updateEmploymentStatus(Long employeeId, StaffStatusChangeRequest request) {
        Employee emp = requireEmployee(employeeId);
        String oldStatus = emp.getEmploymentStatus().name();
        emp.setEmploymentStatus(request.status());
        Employee saved = employeeRepository.save(emp);

        if (saved.getUser() != null) {
            User user = saved.getUser();
            if (request.status() == EmploymentStatus.SUSPENDED) {
                user.setAccountStatus(AccountStatus.SUSPENDED);
                userRepository.save(user);
                refreshTokenService.revokeAllForUser(user.getId());
            } else if (request.status() == EmploymentStatus.DEACTIVATED
                    || request.status() == EmploymentStatus.RESIGNED
                    || request.status() == EmploymentStatus.RETIRED) {
                user.setAccountStatus(AccountStatus.DEACTIVATED);
                userRepository.save(user);
                refreshTokenService.revokeAllForUser(user.getId());
            } else if (request.status() == EmploymentStatus.ACTIVE) {
                user.setAccountStatus(AccountStatus.ACTIVE);
                userRepository.save(user);
            }
        }

        recordAudit("STAFF_STATUS_CHANGE", "Employee", saved.getId(),
                oldStatus + " -> " + request.status() + ": " + request.reason());
        return toStaffResponse(saved);
    }

    @Transactional(readOnly = true)
    public StaffResponse getStaff(Long employeeId) {
        Employee emp = requireEmployee(employeeId);
        enforceDepartmentReadAccess(emp);
        return toStaffResponse(emp);
    }

    @Transactional(readOnly = true)
    public Page<StaffResponse> searchDirectory(
            Long collegeId,
            Long departmentId,
            Long designationId,
            EmploymentType employmentType,
            EmploymentStatus employmentStatus,
            String query,
            Pageable pageable
    ) {
        Long effectiveDeptId = departmentId;
        if (!scopeSecurityService.canReadCollegeStructure()) {
            // Department-scoped user (e.g., HOD) must supply or be restricted to their assigned department
            Long assignedDeptId = scopeSecurityService.requireCurrentUser().getAssignments().stream()
                    .filter(a -> a.scopeType() == ScopeType.DEPARTMENT && a.departmentId() != null)
                    .map(a -> a.departmentId())
                    .findFirst()
                    .orElseThrow(() -> new AccessDeniedException("Not authorized to search staff directory"));
            if (effectiveDeptId != null && !effectiveDeptId.equals(assignedDeptId)) {
                throw new AccessDeniedException("Not authorized to search staff in department " + effectiveDeptId);
            }
            effectiveDeptId = assignedDeptId;
        }
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();
        return employeeRepository.searchDirectory(
                collegeId, effectiveDeptId, designationId, employmentType, employmentStatus, normalizedQuery, pageable
        ).map(this::toStaffResponse);
    }

    @Transactional(readOnly = true)
    public List<EmploymentRecordResponse> getServiceHistory(Long employeeId) {
        Employee emp = requireEmployee(employeeId);
        enforceDepartmentReadAccess(emp);
        return employmentRecordRepository.findByEmployeeIdOrderByEffectiveFromDescIdDesc(employeeId).stream()
                .map(r -> new EmploymentRecordResponse(
                        r.getId(),
                        emp.getId(),
                        r.getDesignation().getTitle(),
                        r.getDepartment() != null ? r.getDepartment().getCode() : null,
                        r.getOffice() != null ? r.getOffice().getName() : null,
                        r.getEmploymentStatus(),
                        r.getEffectiveFrom(),
                        r.getEffectiveTo(),
                        r.getRemarks()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReportingNodeResponse> getOrgHierarchy(Long collegeId) {
        List<Employee> all = employeeRepository.searchDirectory(
                collegeId, null, null, null, EmploymentStatus.ACTIVE, null, Pageable.unpaged()).getContent();
        List<ReportingNodeResponse> roots = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        for (Employee emp : all) {
            boolean hasPrimaryManager = !reportingRelationshipRepository
                    .findByEmployeeIdAndRelationshipTypeAndActiveTrue(emp.getId(), RelationshipType.PRIMARY)
                    .isEmpty();
            if (!hasPrimaryManager) {
                roots.add(buildNode(emp, visited));
            }
        }
        return roots;
    }

    private ReportingNodeResponse buildNode(Employee emp, Set<Long> visited) {
        if (!visited.add(emp.getId())) {
            return new ReportingNodeResponse(emp.getId(), emp.getEmployeeCode(), emp.getFullName(),
                    emp.getCurrentDesignation() != null ? emp.getCurrentDesignation().getTitle() : null,
                    emp.getCurrentDepartment() != null ? emp.getCurrentDepartment().getCode() : null,
                    List.of());
        }
        List<ReportingNodeResponse> children = reportingRelationshipRepository.findByManagerIdAndActiveTrue(emp.getId())
                .stream()
                .filter(rr -> rr.getRelationshipType() == RelationshipType.PRIMARY)
                .map(rr -> buildNode(rr.getEmployee(), visited))
                .toList();
        return new ReportingNodeResponse(
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                emp.getCurrentDesignation() != null ? emp.getCurrentDesignation().getTitle() : null,
                emp.getCurrentDepartment() != null ? emp.getCurrentDepartment().getCode() : null,
                children
        );
    }

    private User provisionStaffUser(StaffOnboardRequest request, Long collegeId, Long departmentId, Long officeId) {
        if (request.username() == null || request.username().isBlank()
                || request.initialPassword() == null || request.initialPassword().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LOGIN_CREDENTIALS_REQUIRED",
                    "Username and initial password are required when createLoginAccount is true");
        }
        String roleCode = (request.initialRoleCode() == null || request.initialRoleCode().isBlank())
                ? "FACULTY"
                : request.initialRoleCode().trim().toUpperCase();
        if (WORKFLOW_ONLY_ROLES.contains(roleCode)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PRIVILEGED_ROLE_REQUIRES_WORKFLOW",
                    "Role " + roleCode + " cannot be assigned directly during onboarding");
        }
        String username = request.username().trim();
        String email = request.officialEmail().trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(username) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USER_ACCOUNT", "Username or email already registered");
        }
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_ROLE", "Role does not exist: " + roleCode));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.initialPassword()));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(true);
        User savedUser = userRepository.save(user);

        UserRole ur = new UserRole();
        ur.setUser(savedUser);
        ur.setRole(role);
        ur.setCollegeId(collegeId);
        ur.setDepartmentId(departmentId);
        ur.setOfficeId(officeId);
        ur.setEffectiveFrom(request.joiningDate());
        ur.setActive(true);
        ur.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        userRoleRepository.save(ur);
        return savedUser;
    }

    private String resolveEmployeeCode(College college, StaffOnboardRequest request) {
        if (request.employeeCode() != null && !request.employeeCode().isBlank()) {
            return request.employeeCode().trim().toUpperCase();
        }
        long nextSeq = employeeRepository.countByCollegeId(college.getId()) + 1;
        String candidate = String.format("%s-%d-%04d", college.getCode(), request.joiningDate().getYear(), nextSeq);
        while (employeeRepository.existsByEmployeeCodeIgnoreCase(candidate)) {
            nextSeq++;
            candidate = String.format("%s-%d-%04d", college.getCode(), request.joiningDate().getYear(), nextSeq);
        }
        return candidate;
    }

    private void enforceDepartmentReadAccess(Employee emp) {
        if (scopeSecurityService.canReadCollegeStructure()) {
            return;
        }
        if (emp.getCurrentDepartment() != null && scopeSecurityService.canAccessDepartment(emp.getCurrentDepartment().getId())) {
            return;
        }
        throw new AccessDeniedException("Not authorized to view employee " + emp.getId());
    }

    private void enforceDepartmentWriteAccess(Employee emp) {
        if (scopeSecurityService.has("STAFF_MANAGE")) {
            return;
        }
        if (emp.getCurrentDepartment() != null && scopeSecurityService.canManageDepartment(emp.getCurrentDepartment().getId())) {
            return;
        }
        throw new AccessDeniedException("Not authorized to update employee " + emp.getId());
    }

    public Employee requireEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EMPLOYEE_NOT_FOUND", "Employee not found: " + id));
    }

    public Designation requireDesignation(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DESIGNATION_NOT_FOUND", "Designation not found: " + id));
    }

    public StaffResponse toStaffResponse(Employee e) {
        StaffProfile p = staffProfileRepository.findById(e.getId()).orElse(null);
        ReportingRelationship primaryMgr = reportingRelationshipRepository
                .findByEmployeeIdAndRelationshipTypeAndActiveTrue(e.getId(), RelationshipType.PRIMARY)
                .stream().findFirst().orElse(null);
        return new StaffResponse(
                e.getId(),
                e.getUser() != null ? e.getUser().getId() : null,
                e.getCollege().getId(),
                e.getEmployeeCode(),
                e.getFullName(),
                e.getGender(),
                e.getOfficialEmail(),
                e.getPersonalPhone(),
                e.getEmergencyContact(),
                e.getJoiningDate(),
                e.getEmploymentType(),
                e.getStaffCategory(),
                e.getEmploymentStatus(),
                e.getCurrentDesignation() != null ? e.getCurrentDesignation().getId() : null,
                e.getCurrentDesignation() != null ? e.getCurrentDesignation().getTitle() : null,
                e.getCurrentDepartment() != null ? e.getCurrentDepartment().getId() : null,
                e.getCurrentDepartment() != null ? e.getCurrentDepartment().getCode() : null,
                e.getCurrentOffice() != null ? e.getCurrentOffice().getId() : null,
                e.getCurrentOffice() != null ? e.getCurrentOffice().getName() : null,
                primaryMgr != null ? primaryMgr.getManager().getId() : null,
                primaryMgr != null ? primaryMgr.getManager().getFullName() : null,
                p != null ? p.getQualification() : null,
                p != null ? p.getSpecialization() : null,
                p != null ? p.getYearsOfExperience() : null
        );
    }

    private DesignationResponse toDesignationResponse(Designation d) {
        return new DesignationResponse(d.getId(), d.getCollege().getId(), d.getCode(), d.getTitle(),
                d.getStaffCategory(), d.getHierarchyRank());
    }

    private void recordAudit(String action, String entityType, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, entityType,
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }
}
