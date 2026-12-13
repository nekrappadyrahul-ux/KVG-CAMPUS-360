package edu.kvgce.campus360.backend.student.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.dto.GuardianLinkRequest;
import edu.kvgce.campus360.backend.student.dto.GuardianResponse;
import edu.kvgce.campus360.backend.student.entity.Guardian;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.entity.StudentGuardian;
import edu.kvgce.campus360.backend.student.repository.GuardianRepository;
import edu.kvgce.campus360.backend.student.repository.StudentGuardianRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuardianService {

    private final GuardianRepository guardianRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final StudentService studentService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public GuardianService(
            GuardianRepository guardianRepository,
            StudentGuardianRepository studentGuardianRepository,
            StudentService studentService,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.guardianRepository = guardianRepository;
        this.studentGuardianRepository = studentGuardianRepository;
        this.studentService = studentService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public GuardianResponse linkGuardian(Long studentId, GuardianLinkRequest request) {
        Student student = studentService.requireStudent(studentId);
        Guardian guardian = guardianRepository.findByPhone(request.phone().trim()).orElseGet(() -> {
            Guardian g = new Guardian();
            g.setFullName(request.fullName().trim());
            g.setPhone(request.phone().trim());
            g.setWhatsappNumber(request.whatsappNumber());
            g.setEmail(request.email());
            g.setVerified(request.verified());
            g.setCommunicationConsent(request.communicationConsent());
            return g;
        });

        if (request.createParentAccount() && guardian.getUser() == null) {
            User parentUser = provisionParentUser(request, student.getCollege().getId());
            guardian.setUser(parentUser);
        }
        guardian.setVerified(request.verified());
        guardian.setCommunicationConsent(request.communicationConsent());
        Guardian savedGuardian = guardianRepository.save(guardian);

        if (studentGuardianRepository.existsByStudentIdAndGuardianId(student.getId(), savedGuardian.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "GUARDIAN_ALREADY_LINKED", "Guardian is already linked to this student");
        }

        StudentGuardian link = new StudentGuardian();
        link.setStudent(student);
        link.setGuardian(savedGuardian);
        link.setRelationship(request.relationship());
        link.setPrimary(request.primary());
        link.setCanViewAcademics(request.canViewAcademics());
        link.setCanViewFees(request.canViewFees());
        link.setCanReceiveReports(request.canReceiveReports());
        StudentGuardian savedLink = studentGuardianRepository.save(link);

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), "GUARDIAN_LINK", "StudentGuardian",
                String.valueOf(savedLink.getId()), null, null,
                "Linked guardian " + savedGuardian.getFullName() + " to student " + student.getAdmissionNumber(),
                "COMPLETED", null, null, null);
        return toResponse(savedLink);
    }

    @Transactional(readOnly = true)
    public List<GuardianResponse> listStudentGuardians(Long studentId) {
        Student s = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(s);
        return studentGuardianRepository.findByStudentId(studentId).stream().map(this::toResponse).toList();
    }

    private User provisionParentUser(GuardianLinkRequest request, Long collegeId) {
        if (request.username() == null || request.username().isBlank()
                || request.initialPassword() == null || request.initialPassword().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LOGIN_CREDENTIALS_REQUIRED",
                    "Username and initial password required when createParentAccount is true");
        }
        String username = request.username().trim();
        String email = request.email() != null && !request.email().isBlank()
                ? request.email().trim().toLowerCase()
                : username.toLowerCase() + "@parents.kvgce.local";
        if (userRepository.existsByUsernameIgnoreCase(username) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_USER_ACCOUNT", "Username or email already exists");
        }
        Role parentRole = roleRepository.findByCode("PARENT")
                .orElseThrow(() -> new IllegalStateException("PARENT role missing"));

        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(request.initialPassword()));
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setMustChangePassword(true);
        User saved = userRepository.save(u);

        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(parentRole);
        ur.setCollegeId(collegeId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        ur.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        userRoleRepository.save(ur);
        return saved;
    }

    private GuardianResponse toResponse(StudentGuardian sg) {
        Guardian g = sg.getGuardian();
        return new GuardianResponse(
                sg.getId(),
                sg.getStudent().getId(),
                g.getId(),
                g.getUser() != null ? g.getUser().getId() : null,
                g.getFullName(),
                g.getPhone(),
                g.getWhatsappNumber(),
                g.getEmail(),
                sg.getRelationship(),
                sg.isPrimary(),
                sg.isCanViewAcademics(),
                sg.isCanViewFees(),
                sg.isCanReceiveReports(),
                g.isVerified(),
                g.isCommunicationConsent()
        );
    }
}
