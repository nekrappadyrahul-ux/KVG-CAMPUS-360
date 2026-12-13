package edu.kvgce.campus360.backend.student.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.kvgce.campus360.backend.academics.entity.Scheme;
import edu.kvgce.campus360.backend.academics.repository.SchemeRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.dto.StudentRegisterRequest;
import edu.kvgce.campus360.backend.student.dto.UsnAssignRequest;
import edu.kvgce.campus360.backend.student.entity.AdmissionQuota;
import edu.kvgce.campus360.backend.student.entity.EntryType;
import edu.kvgce.campus360.backend.student.entity.Guardian;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.entity.StudentGuardian;
import edu.kvgce.campus360.backend.student.repository.MentorAssignmentRepository;
import edu.kvgce.campus360.backend.student.repository.StudentGuardianRepository;
import edu.kvgce.campus360.backend.student.repository.StudentRepository;
import edu.kvgce.campus360.backend.student.repository.StudentStatusHistoryRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

class StudentServiceUnitTest {

    private StudentRepository studentRepository;
    private StudentGuardianRepository studentGuardianRepository;
    private MentorAssignmentRepository mentorAssignmentRepository;
    private CollegeStructureService collegeStructureService;
    private DepartmentProgrammeService departmentProgrammeService;
    private SchemeRepository schemeRepository;
    private ScopeSecurityService scopeSecurityService;
    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentRepository = mock(StudentRepository.class);
        studentGuardianRepository = mock(StudentGuardianRepository.class);
        mentorAssignmentRepository = mock(MentorAssignmentRepository.class);
        collegeStructureService = mock(CollegeStructureService.class);
        departmentProgrammeService = mock(DepartmentProgrammeService.class);
        schemeRepository = mock(SchemeRepository.class);
        scopeSecurityService = mock(ScopeSecurityService.class);

        studentService = new StudentService(
                studentRepository,
                mock(StudentStatusHistoryRepository.class),
                studentGuardianRepository,
                mentorAssignmentRepository,
                collegeStructureService,
                departmentProgrammeService,
                mock(SectionRepository.class),
                schemeRepository,
                mock(UserRepository.class),
                mock(RoleRepository.class),
                mock(UserRoleRepository.class),
                mock(PasswordEncoder.class),
                scopeSecurityService,
                mock(AuditService.class)
        );
    }

    @Test
    void registerRejectsSemesterExceedingProgrammeTotal() {
        College c = mock(College.class);
        Department d = mock(Department.class);
        Programme p = mock(Programme.class);
        Scheme s = mock(Scheme.class);
        when(c.getId()).thenReturn(1L);
        when(d.getCollege()).thenReturn(c);
        when(d.getId()).thenReturn(2L);
        when(p.getDepartment()).thenReturn(d);
        when(p.getTotalSemesters()).thenReturn(8);
        when(collegeStructureService.requireCollege(1L)).thenReturn(c);
        when(departmentProgrammeService.requireDepartment(2L)).thenReturn(d);
        when(departmentProgrammeService.requireProgramme(3L)).thenReturn(p);
        when(schemeRepository.findById(4L)).thenReturn(Optional.of(s));

        StudentRegisterRequest req = new StudentRegisterRequest(
                1L, 2L, 3L, 4L, "ADM-100", null, "Test Student", null,
                null, null, null, null, null, 2026, EntryType.REGULAR, null, AdmissionQuota.KCET,
                9, null, false, false, null, null
        );

        assertThatThrownBy(() -> studentService.registerStudent(req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo("INVALID_SEMESTER_NUMBER"));
    }

    @Test
    void assignUsnRejectsDuplicateUsnWithConflict() {
        Student st = new Student();
        st.setUsn("4KV25CS001");
        when(studentRepository.findById(10L)).thenReturn(Optional.of(st));
        when(studentRepository.existsByUsnIgnoreCase("4KV25CS002")).thenReturn(true);

        assertThatThrownBy(() -> studentService.assignUsn(10L, new UsnAssignRequest("4KV25CS002")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void unverifiedParentCannotReadStudentRecord() {
        AuthenticatedUser parent = new AuthenticatedUser(
                99L, "parent", "p@kvgce.local", "h", AccountStatus.ACTIVE, false, true,
                Set.of("PARENT"), Set.of("PARENT_READ_LINKED"), List.of(), List.of()
        );
        when(scopeSecurityService.requireCurrentUser()).thenReturn(parent);

        Department d = mock(Department.class);
        when(d.getId()).thenReturn(2L);
        Student st = mock(Student.class);
        when(st.getId()).thenReturn(50L);
        when(st.getDepartment()).thenReturn(d);
        when(st.getUser()).thenReturn(null);

        Guardian unverifiedGuardian = new Guardian();
        unverifiedGuardian.setVerified(false);
        StudentGuardian link = new StudentGuardian();
        link.setGuardian(unverifiedGuardian);
        link.setCanViewAcademics(true);
        when(studentGuardianRepository.findByStudentIdAndGuardianUserId(50L, 99L)).thenReturn(Optional.of(link));

        assertThatThrownBy(() -> studentService.enforceReadAccess(st))
                .isInstanceOf(AccessDeniedException.class);
    }
}
