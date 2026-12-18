package edu.kvgce.campus360.web.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ErpViewsSmokeTest {

    @Test
    void constructsAllNewErpVaadinViewsWithoutExceptions() {
        BackendApiClient api = mock(BackendApiClient.class);
        when(api.hasAnyPermission(org.mockito.ArgumentMatchers.<String>any())).thenReturn(true);
        when(api.listColleges()).thenReturn(List.of(Map.of("id", 1L, "name", "KVGCE", "code", "KVGCE")));
        when(api.listDepartments(anyLong(), anyBoolean())).thenReturn(List.of(Map.of("id", 1L, "code", "CSE", "name", "CSE", "active", true)));
        when(api.listProgrammes(anyLong(), anyBoolean())).thenReturn(List.of(Map.of("id", 1L, "code", "BE-CSE", "name", "B.E. CSE", "active", true)));
        when(api.listAcademicYears(anyLong())).thenReturn(List.of(Map.of("id", 1L, "yearCode", "2025-26", "current", true)));
        when(api.listStaff(anyLong(), anyString(), anyInt(), anyInt())).thenReturn(Map.of("content", List.of()));
        when(api.listDesignations(anyLong())).thenReturn(List.of(Map.of("id", 1L, "name", "Professor")));
        when(api.getOrgHierarchy(anyLong())).thenReturn(List.of());
        when(api.listHodAppointments(anyLong())).thenReturn(List.of());
        when(api.listStudents(anyLong(), anyString(), anyInt(), anyInt())).thenReturn(Map.of("content", List.of()));
        when(api.getSectionTimetable(anyLong())).thenReturn(List.of());
        when(api.listAssessments(anyLong(), anyLong())).thenReturn(List.of());
        when(api.listExamSessions(anyLong())).thenReturn(List.of());
        when(api.getStudentInvoices(anyLong())).thenReturn(List.of());
        when(api.listHostels(anyLong())).thenReturn(List.of());
        when(api.listBooks(anyLong(), anyString())).thenReturn(List.of());
        when(api.listLabEquipment(anyLong())).thenReturn(List.of());
        when(api.listPlacementDrives(anyLong())).thenReturn(List.of());

        assertDoesNotThrow(() -> new ChangePasswordView(api));
        assertDoesNotThrow(() -> new InstitutionAdminView(api));
        assertDoesNotThrow(() -> new StaffManagementView(api));
        assertDoesNotThrow(() -> new StudentManagementView(api));
        assertDoesNotThrow(() -> new AcademicOperationsView(api));
        assertDoesNotThrow(() -> new ExamFinanceView(api));
        assertDoesNotThrow(() -> new CampusOperationsView(api));
        assertDoesNotThrow(() -> new CampusHubView(api));
        assertDoesNotThrow(() -> new ReportsView(api));
    }
}
