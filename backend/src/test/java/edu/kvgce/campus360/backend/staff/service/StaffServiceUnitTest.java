package edu.kvgce.campus360.backend.staff.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.repository.OfficeRepository;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.RefreshTokenService;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.dto.EmploymentRecordResponse;
import edu.kvgce.campus360.backend.staff.dto.ReportingRelationshipRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffOnboardRequest;
import edu.kvgce.campus360.backend.staff.dto.StaffResponse;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import edu.kvgce.campus360.backend.staff.entity.RelationshipType;
import edu.kvgce.campus360.backend.staff.entity.ReportingRelationship;
import edu.kvgce.campus360.backend.staff.entity.StaffCategory;
import edu.kvgce.campus360.backend.staff.repository.DepartmentAssignmentRepository;
import edu.kvgce.campus360.backend.staff.repository.DesignationRepository;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import edu.kvgce.campus360.backend.staff.repository.EmploymentRecordRepository;
import edu.kvgce.campus360.backend.staff.repository.ReportingRelationshipRepository;
import edu.kvgce.campus360.backend.staff.repository.StaffProfileRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

class StaffServiceUnitTest {

    private EmployeeRepository employeeRepository;
    private ReportingRelationshipRepository reportingRelationshipRepository;
    private CollegeStructureService collegeStructureService;
    private StaffService staffService;
    private final StaffExportService staffExportService = new StaffExportService();

    private College kvg;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        reportingRelationshipRepository = mock(ReportingRelationshipRepository.class);
        collegeStructureService = mock(CollegeStructureService.class);
        ScopeSecurityService scopeSecurityService = mock(ScopeSecurityService.class);

        staffService = new StaffService(
                mock(DesignationRepository.class),
                employeeRepository,
                mock(StaffProfileRepository.class),
                mock(EmploymentRecordRepository.class),
                reportingRelationshipRepository,
                mock(DepartmentAssignmentRepository.class),
                mock(OfficeRepository.class),
                collegeStructureService,
                mock(DepartmentProgrammeService.class),
                mock(UserRepository.class),
                mock(RoleRepository.class),
                mock(UserRoleRepository.class),
                mock(PasswordEncoder.class),
                mock(RefreshTokenService.class),
                scopeSecurityService,
                mock(AuditService.class)
        );

        kvg = mock(College.class);
        when(kvg.getId()).thenReturn(1L);
        when(kvg.getCode()).thenReturn("KVGCE");
        when(collegeStructureService.requireCollege(1L)).thenReturn(kvg);

        AuthenticatedUser registrar = new AuthenticatedUser(
                10L, "registrar", "reg@kvgce.edu.in", "hash",
                AccountStatus.ACTIVE, false, true,
                Set.of("REGISTRAR"), Set.of("STAFF_MANAGE"),
                List.of(), List.of()
        );
        when(scopeSecurityService.requireCurrentUser()).thenReturn(registrar);
    }

    @Test
    void onboardingCannotDirectlyAssignHodOrPrincipalRole() {
        StaffOnboardRequest req = new StaffOnboardRequest(
                1L, "KVG-2026-0099", "Dr. Demo", "Female", "demo@kvgce.edu.in",
                null, null, LocalDate.of(2026, 8, 1), EmploymentType.PERMANENT, StaffCategory.TEACHING,
                null, null, null, null, null, null, null, null,
                true, "demo.hod", "StrongPass#2026!", "HOD"
        );

        assertThatThrownBy(() -> staffService.onboardStaff(req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiEx.getErrorCode()).isEqualTo("PRIVILEGED_ROLE_REQUIRES_WORKFLOW");
                });
    }

    @Test
    void reportingRelationshipRejectsSelfReportingAndDirectCycle() {
        assertThatThrownBy(() -> staffService.assignReportingRelationship(5L,
                new ReportingRelationshipRequest(5L, RelationshipType.PRIMARY, LocalDate.now())))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo("SELF_REPORTING_INVALID"));

        Employee empA = mock(Employee.class);
        Employee empB = mock(Employee.class);
        when(empA.getId()).thenReturn(1L);
        when(empB.getId()).thenReturn(2L);
        when(empA.getCollege()).thenReturn(kvg);
        when(empB.getCollege()).thenReturn(kvg);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(empA));
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(empB));

        ReportingRelationship cycleLink = new ReportingRelationship();
        cycleLink.setEmployee(empB);
        cycleLink.setManager(empA);
        when(reportingRelationshipRepository.findByEmployeeIdAndActiveTrue(2L)).thenReturn(List.of(cycleLink));

        assertThatThrownBy(() -> staffService.assignReportingRelationship(1L,
                new ReportingRelationshipRequest(2L, RelationshipType.PRIMARY, LocalDate.now())))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo("REPORTING_CYCLE_DETECTED"));
    }

    @Test
    void exportsProduceValidExcelAndPdfBytes() throws Exception {
        StaffResponse staff = new StaffResponse(
                1L, 10L, 1L, "KVG-2026-0001", "Prof. Ananya", "Female", "ananya@kvgce.edu.in",
                "9900112233", null, LocalDate.of(2024, 7, 1),
                EmploymentType.PERMANENT, StaffCategory.TEACHING, EmploymentStatus.ACTIVE,
                1L, "Assistant Professor", 2L, "CSE", null, null, null, null, "M.Tech", "AI", null
        );
        EmploymentRecordResponse rec = new EmploymentRecordResponse(
                1L, 1L, "Assistant Professor", "CSE", null, "ACTIVE", LocalDate.of(2024, 7, 1), null, "Initial onboarding"
        );

        byte[] xlsx = staffExportService.exportDirectoryExcel(List.of(staff));
        byte[] pdf = staffExportService.exportServiceHistoryPdf(staff, List.of(rec));

        assertThat(xlsx.length).isGreaterThan(100);
        assertThat(xlsx[0]).isEqualTo((byte) 'P');
        assertThat(xlsx[1]).isEqualTo((byte) 'K');

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
