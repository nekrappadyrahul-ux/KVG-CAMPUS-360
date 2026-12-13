package edu.kvgce.campus360.backend.institution.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.dto.AcademicYearRequest;
import edu.kvgce.campus360.backend.institution.dto.DepartmentRequest;
import edu.kvgce.campus360.backend.institution.dto.DepartmentResponse;
import edu.kvgce.campus360.backend.institution.dto.ProgrammeRequest;
import edu.kvgce.campus360.backend.institution.dto.SemesterRequest;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.DepartmentType;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.entity.ProgrammeLevel;
import edu.kvgce.campus360.backend.institution.entity.TermType;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.DepartmentRepository;
import edu.kvgce.campus360.backend.institution.repository.LaboratoryRepository;
import edu.kvgce.campus360.backend.institution.repository.ProgrammeRepository;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class InstitutionServiceUnitTest {

    private DepartmentRepository departmentRepository;
    private ProgrammeRepository programmeRepository;
    private AcademicYearRepository academicYearRepository;
    private SemesterRepository semesterRepository;
    private CollegeStructureService collegeStructureService;
    private ScopeSecurityService scopeSecurityService;
    private AuditService auditService;

    private DepartmentProgrammeService departmentProgrammeService;
    private AcademicCalendarService academicCalendarService;

    private College kvg;

    @BeforeEach
    void setUp() {
        departmentRepository = mock(DepartmentRepository.class);
        programmeRepository = mock(ProgrammeRepository.class);
        LaboratoryRepository laboratoryRepository = mock(LaboratoryRepository.class);
        academicYearRepository = mock(AcademicYearRepository.class);
        semesterRepository = mock(SemesterRepository.class);
        SectionRepository sectionRepository = mock(SectionRepository.class);
        collegeStructureService = mock(CollegeStructureService.class);
        scopeSecurityService = mock(ScopeSecurityService.class);
        auditService = mock(AuditService.class);

        departmentProgrammeService = new DepartmentProgrammeService(
                departmentRepository, programmeRepository, laboratoryRepository,
                collegeStructureService, scopeSecurityService, auditService
        );
        academicCalendarService = new AcademicCalendarService(
                academicYearRepository, semesterRepository, sectionRepository,
                collegeStructureService, departmentProgrammeService, scopeSecurityService, auditService
        );

        kvg = new College();
        kvg.setCode("KVGCE");
        kvg.setName("KVGCE Sullia");
        kvg.setShortName("KVGCE");

        AuthenticatedUser registrar = new AuthenticatedUser(
                10L, "registrar", "reg@kvgce.edu.in", "hash",
                AccountStatus.ACTIVE, false, true,
                Set.of("REGISTRAR"), Set.of("COLLEGE_MANAGE", "DEPARTMENT_MANAGE_ALL"),
                List.of(), List.of()
        );
        when(scopeSecurityService.requireCurrentUser()).thenReturn(registrar);
    }

    @Test
    void duplicateDepartmentCodeThrowsConflict() {
        when(collegeStructureService.requireCollege(1L)).thenReturn(kvg);
        // kvg.getId() is null in unit test, so stub with any()
        when(departmentRepository.existsByCollegeIdAndCodeIgnoreCase(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> departmentProgrammeService.createDepartment(
                new DepartmentRequest(1L, "CSE", "Computer Science", DepartmentType.ACADEMIC)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void duplicateProgrammeCodeThrowsConflict() {
        Department dept = mock(Department.class);
        College c = mock(College.class);
        when(c.getId()).thenReturn(1L);
        when(dept.getCollege()).thenReturn(c);
        when(collegeStructureService.requireCollege(1L)).thenReturn(c);
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(dept));
        when(programmeRepository.existsByCollegeIdAndCodeIgnoreCase(1L, "BE-CSE")).thenReturn(true);

        assertThatThrownBy(() -> departmentProgrammeService.createProgramme(
                new ProgrammeRequest(1L, 2L, "BE-CSE", "B.E. CSE", ProgrammeLevel.UG, 4, 8, 120)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void archiveAndRestoreDepartmentTogglesActiveAndArchivedAt() {
        College c = mock(College.class);
        when(c.getId()).thenReturn(1L);
        Department dept = new Department();
        dept.setCollege(c);
        dept.setCode("MECH");
        dept.setName("Mechanical");
        dept.setActive(true);
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(dept));
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        DepartmentResponse archived = departmentProgrammeService.archiveDepartment(5L);
        assertThat(archived.active()).isFalse();
        assertThat(archived.archivedAt()).isNotNull();

        DepartmentResponse restored = departmentProgrammeService.restoreDepartment(5L);
        assertThat(restored.active()).isTrue();
        assertThat(restored.archivedAt()).isNull();
        verify(auditService, org.mockito.Mockito.times(2))
                .record(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void academicYearRejectsEndBeforeStartAndSemesterRejectsOutOfBounds() {
        when(collegeStructureService.requireCollege(1L)).thenReturn(kvg);
        assertThatThrownBy(() -> academicCalendarService.createAcademicYear(
                new AcademicYearRequest(1L, "2026-27", LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 1), true)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        College c = mock(College.class);
        when(c.getId()).thenReturn(1L);
        AcademicYear ay = new AcademicYear();
        ay.setCollege(c);
        ay.setYearLabel("2026-27");
        Programme prog = new Programme();
        prog.setCollege(c);
        prog.setTotalSemesters(8);
        when(academicYearRepository.findById(3L)).thenReturn(Optional.of(ay));
        when(programmeRepository.findById(4L)).thenReturn(Optional.of(prog));

        assertThatThrownBy(() -> academicCalendarService.createSemester(
                new SemesterRequest(3L, 4L, 9, TermType.ODD, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo("INVALID_SEMESTER_NUMBER"));
    }
}
