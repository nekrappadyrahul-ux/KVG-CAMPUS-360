package edu.kvgce.campus360.backend.student.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.service.AcademicCalendarService;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.service.StaffService;
import edu.kvgce.campus360.backend.student.dto.MentorAssignRequest;
import edu.kvgce.campus360.backend.student.dto.MentorAssignmentResponse;
import edu.kvgce.campus360.backend.student.dto.MentorWorkloadResponse;
import edu.kvgce.campus360.backend.student.entity.MentorAssignment;
import edu.kvgce.campus360.backend.student.entity.MentorAssignmentType;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.repository.MentorAssignmentRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MentorService {

    private final MentorAssignmentRepository mentorAssignmentRepository;
    private final StudentService studentService;
    private final StaffService staffService;
    private final SectionRepository sectionRepository;
    private final AcademicCalendarService academicCalendarService;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public MentorService(
            MentorAssignmentRepository mentorAssignmentRepository,
            StudentService studentService,
            StaffService staffService,
            SectionRepository sectionRepository,
            AcademicCalendarService academicCalendarService,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.mentorAssignmentRepository = mentorAssignmentRepository;
        this.studentService = studentService;
        this.staffService = staffService;
        this.sectionRepository = sectionRepository;
        this.academicCalendarService = academicCalendarService;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public MentorAssignmentResponse assignMentor(MentorAssignRequest request) {
        Student student = studentService.requireStudent(request.studentId());
        if (!scopeSecurityService.has("STUDENT_MANAGE")
                && !scopeSecurityService.canManageDepartment(student.getDepartment().getId())) {
            throw new AccessDeniedException("Not authorized to assign mentor for student in department " + student.getDepartment().getId());
        }
        Employee mentor = staffService.requireEmployee(request.mentorEmployeeId());
        if (!mentor.getCollege().getId().equals(student.getCollege().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Mentor and student belong to different colleges");
        }
        AcademicYear ay = academicCalendarService.requireAcademicYear(request.academicYearId());
        Section section = request.sectionId() != null
                ? sectionRepository.findById(request.sectionId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"))
                : student.getCurrentSection();

        if (request.assignmentType() == MentorAssignmentType.PRIMARY) {
            List<MentorAssignment> existing = mentorAssignmentRepository
                    .findByStudentIdAndAssignmentTypeAndActiveTrue(student.getId(), MentorAssignmentType.PRIMARY);
            for (MentorAssignment prev : existing) {
                prev.setActive(false);
                prev.setEffectiveTo(request.effectiveFrom());
            }
            mentorAssignmentRepository.saveAll(existing);
        }

        MentorAssignment ma = new MentorAssignment();
        ma.setStudent(student);
        ma.setMentor(mentor);
        ma.setSection(section);
        ma.setAcademicYear(ay);
        ma.setAssignmentType(request.assignmentType());
        ma.setEffectiveFrom(request.effectiveFrom());
        ma.setActive(true);
        ma.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        MentorAssignment saved = mentorAssignmentRepository.save(ma);

        ensureMentorRoleAssigned(mentor, student);

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), "MENTOR_ASSIGN", "MentorAssignment",
                String.valueOf(saved.getId()), null, null,
                "Assigned mentor " + mentor.getEmployeeCode() + " to student " + student.getAdmissionNumber(),
                "COMPLETED", null, null, null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MentorAssignmentResponse> listMyMentees() {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        return mentorAssignmentRepository.findByMentorUserIdAndActiveTrue(current.getUserId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MentorWorkloadResponse getMentorWorkload(Long mentorEmployeeId) {
        Employee emp = staffService.requireEmployee(mentorEmployeeId);
        if (!scopeSecurityService.canReadCollegeStructure()
                && (emp.getCurrentDepartment() == null || !scopeSecurityService.canAccessDepartment(emp.getCurrentDepartment().getId()))) {
            throw new AccessDeniedException("Not authorized to view workload for mentor " + mentorEmployeeId);
        }
        long count = mentorAssignmentRepository.countByMentorIdAndActiveTrue(mentorEmployeeId);
        return new MentorWorkloadResponse(emp.getId(), emp.getEmployeeCode(), emp.getFullName(), count);
    }

    private void ensureMentorRoleAssigned(Employee mentor, Student student) {
        if (mentor.getUser() == null) {
            return;
        }
        boolean alreadyHasMentor = userRoleRepository.findActiveAssignments(mentor.getUser().getId(), LocalDate.now())
                .stream().anyMatch(ur -> "MENTOR".equals(ur.getRole().getCode()));
        if (alreadyHasMentor) {
            return;
        }
        Role mentorRole = roleRepository.findByCode("MENTOR")
                .orElseThrow(() -> new IllegalStateException("MENTOR role missing"));
        UserRole ur = new UserRole();
        ur.setUser(mentor.getUser());
        ur.setRole(mentorRole);
        ur.setCollegeId(mentor.getCollege().getId());
        ur.setDepartmentId(student.getDepartment().getId());
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        ur.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        userRoleRepository.save(ur);
    }

    private MentorAssignmentResponse toResponse(MentorAssignment ma) {
        return new MentorAssignmentResponse(
                ma.getId(),
                ma.getStudent().getId(),
                ma.getStudent().getFullName(),
                ma.getStudent().getUsn(),
                ma.getMentor().getId(),
                ma.getMentor().getFullName(),
                ma.getSection() != null ? ma.getSection().getId() : null,
                ma.getAcademicYear().getId(),
                ma.getAssignmentType(),
                ma.getEffectiveFrom(),
                ma.getEffectiveTo(),
                ma.isActive()
        );
    }
}
