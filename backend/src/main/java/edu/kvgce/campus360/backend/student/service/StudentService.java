package edu.kvgce.campus360.backend.student.service;

import edu.kvgce.campus360.backend.academics.entity.Scheme;
import edu.kvgce.campus360.backend.academics.repository.SchemeRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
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
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.dto.BulkImportResponse;
import edu.kvgce.campus360.backend.student.dto.StudentPromoteRequest;
import edu.kvgce.campus360.backend.student.dto.StudentRegisterRequest;
import edu.kvgce.campus360.backend.student.dto.StudentResponse;
import edu.kvgce.campus360.backend.student.dto.UsnAssignRequest;
import edu.kvgce.campus360.backend.student.entity.AdmissionQuota;
import edu.kvgce.campus360.backend.student.entity.EntryType;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.entity.StudentGuardian;
import edu.kvgce.campus360.backend.student.entity.StudentStatus;
import edu.kvgce.campus360.backend.student.entity.StudentStatusHistory;
import edu.kvgce.campus360.backend.student.repository.MentorAssignmentRepository;
import edu.kvgce.campus360.backend.student.repository.StudentGuardianRepository;
import edu.kvgce.campus360.backend.student.repository.StudentRepository;
import edu.kvgce.campus360.backend.student.repository.StudentStatusHistoryRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final StudentStatusHistoryRepository statusHistoryRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final MentorAssignmentRepository mentorAssignmentRepository;
    private final CollegeStructureService collegeStructureService;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final SectionRepository sectionRepository;
    private final SchemeRepository schemeRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public StudentService(
            StudentRepository studentRepository,
            StudentStatusHistoryRepository statusHistoryRepository,
            StudentGuardianRepository studentGuardianRepository,
            MentorAssignmentRepository mentorAssignmentRepository,
            CollegeStructureService collegeStructureService,
            DepartmentProgrammeService departmentProgrammeService,
            SectionRepository sectionRepository,
            SchemeRepository schemeRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.studentRepository = studentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.studentGuardianRepository = studentGuardianRepository;
        this.mentorAssignmentRepository = mentorAssignmentRepository;
        this.collegeStructureService = collegeStructureService;
        this.departmentProgrammeService = departmentProgrammeService;
        this.sectionRepository = sectionRepository;
        this.schemeRepository = schemeRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public StudentResponse registerStudent(StudentRegisterRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        Department dept = departmentProgrammeService.requireDepartment(request.departmentId());
        Programme prog = departmentProgrammeService.requireProgramme(request.programmeId());
        Scheme scheme = schemeRepository.findById(request.schemeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEME_NOT_FOUND", "Scheme not found"));

        if (!dept.getCollege().getId().equals(college.getId()) || !prog.getDepartment().getId().equals(dept.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INSTITUTION_HIERARCHY_MISMATCH",
                    "Programme/Department/College hierarchy mismatch");
        }
        if (request.currentSemester() > prog.getTotalSemesters()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEMESTER_NUMBER",
                    "Semester cannot exceed programme total semesters: " + prog.getTotalSemesters());
        }

        String admNo = request.admissionNumber().trim().toUpperCase();
        if (studentRepository.existsByAdmissionNumberIgnoreCase(admNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_ADMISSION_NUMBER", "Admission number already exists: " + admNo);
        }
        String normalizedUsn = (request.usn() != null && !request.usn().isBlank()) ? request.usn().trim().toUpperCase() : null;
        if (normalizedUsn != null && studentRepository.existsByUsnIgnoreCase(normalizedUsn)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USN", "USN already assigned: " + normalizedUsn);
        }

        Section section = null;
        if (request.currentSectionId() != null) {
            section = sectionRepository.findById(request.currentSectionId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
            if (!section.getProgramme().getId().equals(prog.getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "SECTION_PROGRAMME_MISMATCH", "Section does not match programme");
            }
        }

        User user = null;
        if (request.createLoginAccount()) {
            user = provisionStudentUser(request, college.getId(), dept.getId());
        }

        Student st = new Student();
        st.setUser(user);
        st.setCollege(college);
        st.setDepartment(dept);
        st.setProgramme(prog);
        st.setScheme(scheme);
        st.setAdmissionNumber(admNo);
        st.setUsn(normalizedUsn);
        st.setFullName(request.fullName().trim());
        st.setDateOfBirth(request.dateOfBirth());
        st.setOfficialEmail(request.officialEmail() != null ? request.officialEmail().trim().toLowerCase() : null);
        st.setPhone(request.phone());
        st.setEmergencyContact(request.emergencyContact());
        st.setAddressLine(request.addressLine());
        st.setBloodGroup(request.bloodGroup());
        st.setAdmissionYear(request.admissionYear());
        st.setEntryType(request.entryType());
        st.setAdmissionCategory(request.admissionCategory());
        st.setAdmissionQuota(request.admissionQuota());
        st.setCurrentSemester(request.currentSemester());
        st.setCurrentSection(section);
        st.setStudentStatus(StudentStatus.ACTIVE);
        st.setHostelResident(request.hostelResident());
        Student saved = studentRepository.save(st);

        saveStatusHistory(saved, null, StudentStatus.ACTIVE.name(), "Student registered");
        recordAudit("STUDENT_REGISTER", saved.getId(), "Registered student " + saved.getAdmissionNumber());
        return toResponse(saved);
    }

    @Transactional
    public StudentResponse assignUsn(Long studentId, UsnAssignRequest request) {
        Student student = requireStudent(studentId);
        String usn = request.usn().trim().toUpperCase();
        if (studentRepository.existsByUsnIgnoreCase(usn) && !usn.equalsIgnoreCase(student.getUsn())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USN", "USN already assigned: " + usn);
        }
        student.setUsn(usn);
        Student saved = studentRepository.save(student);
        recordAudit("STUDENT_ASSIGN_USN", saved.getId(), "Assigned USN " + usn);
        return toResponse(saved);
    }

    @Transactional
    public StudentResponse promoteOrUpdateAcademicState(Long studentId, StudentPromoteRequest request) {
        Student student = requireStudent(studentId);
        String oldStatus = student.getStudentStatus().name();

        if (request.newDepartmentId() != null) {
            Department newDept = departmentProgrammeService.requireDepartment(request.newDepartmentId());
            if (!newDept.getCollege().getId().equals(student.getCollege().getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Department belongs to another college");
            }
            student.setDepartment(newDept);
        }
        if (request.newSemester() != null) {
            if (request.newSemester() > student.getProgramme().getTotalSemesters()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEMESTER_NUMBER", "Exceeds programme semesters");
            }
            student.setCurrentSemester(request.newSemester());
        }
        if (request.newSectionId() != null) {
            Section sec = sectionRepository.findById(request.newSectionId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
            student.setCurrentSection(sec);
        }
        if (request.newStatus() != null && request.newStatus() != student.getStudentStatus()) {
            student.setStudentStatus(request.newStatus());
            saveStatusHistory(student, oldStatus, request.newStatus().name(), request.reason());
        }
        Student saved = studentRepository.save(student);
        recordAudit("STUDENT_ACADEMIC_UPDATE", saved.getId(),
                request.reason() != null ? request.reason() : "Updated semester/section/status");
        return toResponse(saved);
    }

    @Transactional
    public BulkImportResponse bulkImportExcel(
            Long collegeId,
            Long departmentId,
            Long programmeId,
            Long schemeId,
            InputStream excelStream
    ) throws IOException {
        DataFormatter formatter = new DataFormatter();
        int imported = 0;
        List<String> skipped = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(excelStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                String admNo = formatter.formatCellValue(row.getCell(0)).trim().toUpperCase();
                String fullName = formatter.formatCellValue(row.getCell(1)).trim();
                String email = formatter.formatCellValue(row.getCell(2)).trim();
                String phone = formatter.formatCellValue(row.getCell(3)).trim();
                String yearStr = formatter.formatCellValue(row.getCell(4)).trim();
                String quotaStr = formatter.formatCellValue(row.getCell(5)).trim().toUpperCase();

                if (admNo.isBlank() || fullName.isBlank()) {
                    skipped.add("Row " + (r + 1) + ": missing admission number or name");
                    continue;
                }
                if (studentRepository.existsByAdmissionNumberIgnoreCase(admNo)) {
                    skipped.add("Row " + (r + 1) + ": duplicate admission number " + admNo);
                    continue;
                }
                int admYear = yearStr.isBlank() ? LocalDate.now().getYear() : Integer.parseInt(yearStr);
                AdmissionQuota quota = quotaStr.isBlank() ? AdmissionQuota.OTHER : AdmissionQuota.valueOf(quotaStr);

                registerStudent(new StudentRegisterRequest(
                        collegeId, departmentId, programmeId, schemeId,
                        admNo, null, fullName, null, email.isBlank() ? null : email,
                        phone.isBlank() ? null : phone, null, null, null,
                        admYear, EntryType.REGULAR, null, quota, 1, null, false, false, null, null
                ));
                imported++;
            }
        }
        return new BulkImportResponse(imported, skipped.size(), skipped);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(Long studentId) {
        Student s = requireStudent(studentId);
        enforceReadAccess(s);
        return toResponse(s);
    }

    @Transactional(readOnly = true)
    public StudentResponse getMyStudentProfile() {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        Student s = studentRepository.findByUserId(current.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_PROFILE_NOT_FOUND", "No student profile linked to user"));
        return toResponse(s);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getMyLinkedStudentsForParent() {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        return studentGuardianRepository.findByGuardianUserId(current.getUserId()).stream()
                .filter(link -> link.getGuardian().isVerified() && link.isCanViewAcademics())
                .map(StudentGuardian::getStudent)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentResponse> searchStudents(
            Long collegeId,
            Long departmentId,
            Integer semester,
            Long sectionId,
            StudentStatus status,
            String query,
            Pageable pageable
    ) {
        Long effectiveDeptId = departmentId;
        if (!scopeSecurityService.canReadCollegeStructure() && !scopeSecurityService.hasRole("ADMISSION_OFFICER")) {
            Long assignedDeptId = scopeSecurityService.requireCurrentUser().getAssignments().stream()
                    .filter(a -> a.scopeType() == ScopeType.DEPARTMENT && a.departmentId() != null)
                    .map(a -> a.departmentId())
                    .findFirst()
                    .orElseThrow(() -> new AccessDeniedException("Not authorized to search college student directory"));
            if (effectiveDeptId != null && !effectiveDeptId.equals(assignedDeptId)) {
                throw new AccessDeniedException("Not authorized to search students in department " + effectiveDeptId);
            }
            effectiveDeptId = assignedDeptId;
        }
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();
        return studentRepository.searchStudents(
                collegeId, effectiveDeptId, semester, sectionId, status, normalizedQuery, pageable
        ).map(this::toResponse);
    }

    public void enforceReadAccess(Student s) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        if (scopeSecurityService.canReadCollegeStructure() || scopeSecurityService.hasRole("ADMISSION_OFFICER")) {
            return;
        }
        if (scopeSecurityService.canAccessDepartment(s.getDepartment().getId())) {
            return;
        }
        if (s.getUser() != null && s.getUser().getId().equals(current.getUserId())) {
            return;
        }
        if (mentorAssignmentRepository.existsByStudentIdAndMentorUserIdAndActiveTrue(s.getId(), current.getUserId())) {
            return;
        }
        boolean parentAuthorized = studentGuardianRepository
                .findByStudentIdAndGuardianUserId(s.getId(), current.getUserId())
                .map(link -> link.getGuardian().isVerified() && link.isCanViewAcademics())
                .orElse(false);
        if (parentAuthorized) {
            return;
        }
        throw new AccessDeniedException("Not authorized to access student " + s.getId());
    }

    public Student requireStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student not found: " + id));
    }

    private User provisionStudentUser(StudentRegisterRequest request, Long collegeId, Long departmentId) {
        if (request.username() == null || request.username().isBlank()
                || request.initialPassword() == null || request.initialPassword().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LOGIN_CREDENTIALS_REQUIRED",
                    "Username and initial password required when createLoginAccount is true");
        }
        String username = request.username().trim();
        String email = request.officialEmail() != null && !request.officialEmail().isBlank()
                ? request.officialEmail().trim().toLowerCase()
                : username.toLowerCase() + "@students.kvgce.local";
        if (userRepository.existsByUsernameIgnoreCase(username) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USER_ACCOUNT", "Username or email already exists");
        }
        Role studentRole = roleRepository.findByCode("STUDENT")
                .orElseThrow(() -> new IllegalStateException("STUDENT role missing"));

        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(request.initialPassword()));
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setMustChangePassword(true);
        User saved = userRepository.save(u);

        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(studentRole);
        ur.setCollegeId(collegeId);
        ur.setDepartmentId(departmentId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        ur.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        userRoleRepository.save(ur);
        return saved;
    }

    private void saveStatusHistory(Student student, String oldStatus, String newStatus, String reason) {
        StudentStatusHistory h = new StudentStatusHistory();
        h.setStudent(student);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        h.setReason(reason);
        h.setChangedBy(scopeSecurityService.requireCurrentUser().getUserId());
        statusHistoryRepository.save(h);
    }

    private void recordAudit(String action, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, "Student",
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }

    public StudentResponse toResponse(Student s) {
        return new StudentResponse(
                s.getId(),
                s.getUser() != null ? s.getUser().getId() : null,
                s.getCollege().getId(),
                s.getDepartment().getId(),
                s.getDepartment().getCode(),
                s.getProgramme().getId(),
                s.getProgramme().getCode(),
                s.getScheme().getId(),
                s.getScheme().getCode(),
                s.getAdmissionNumber(),
                s.getUsn(),
                s.getFullName(),
                s.getDateOfBirth(),
                s.getOfficialEmail(),
                s.getPhone(),
                s.getAdmissionYear(),
                s.getEntryType(),
                s.getAdmissionQuota(),
                s.getCurrentSemester(),
                s.getCurrentSection() != null ? s.getCurrentSection().getId() : null,
                s.getCurrentSection() != null ? s.getCurrentSection().getSectionCode() : null,
                s.getStudentStatus(),
                s.isHostelResident()
        );
    }
}
