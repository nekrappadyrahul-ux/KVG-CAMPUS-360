package edu.kvgce.campus360.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DesktopApiClientTest {

    @Test
    void startsUnauthenticatedAndRejectsProtectedCallsWithoutToken() {
        DesktopApiClient client = new DesktopApiClient("http://localhost:8080");
        assertFalse(client.isAuthenticated());
        assertNull(client.getUsername());
        assertThrows(IllegalStateException.class, client::getDashboardSummary);
    }

    @Test
    void extractsServerRolesAndPermissionsFromNestedLoginProfile() throws IOException {
        Map<String, Object> response = Map.of("user", Map.of(
                "username", "mentor",
                "roles", List.of("MENTOR"),
                "permissions", List.of("STUDENT_READ_MENTEES")
        ));

        Map<String, Object> user = DesktopApiClient.userProfile(response);

        assertEquals("mentor", user.get("username"));
        assertEquals(List.of("MENTOR"), DesktopApiClient.stringList(user.get("roles"), "roles"));
        assertEquals(List.of("STUDENT_READ_MENTEES"),
                DesktopApiClient.stringList(user.get("permissions"), "permissions"));
    }

    @Test
    void parsesPagedNotificationsAndRejectsInvalidRows() throws IOException {
        Map<String, Object> page = Map.of(
                "content", List.of(Map.of("id", 1, "title", "Attendance update")),
                "page", Map.of("totalPages", 2, "totalElements", 31)
        );

        DesktopApiClient.NotificationPage parsed = DesktopApiClient.parseNotificationPage(page);

        assertEquals(1, parsed.notifications().size());
        assertEquals("Attendance update", parsed.notifications().get(0).get("title"));
        assertEquals(2, parsed.totalPages());
        assertEquals(31, parsed.totalElements());
        assertThrows(IOException.class, () -> DesktopApiClient.parseNotificationPage(Map.of(
                "content", List.of("bad"),
                "page", Map.of("totalPages", 1, "totalElements", 1)
        )));
    }

    @Test
    void migrationRowsOmitUnverifiedHealthFlags() throws IOException {
        Map<String, Object> response = Map.of(
                "databaseStatus", "UP",
                "backupDirectoryConfigured", true,
                "recentMigrations", List.of(Map.of(
                        "version", "V4",
                        "description", "Core data",
                        "installed_on", "2026-01-01",
                        "success", true
                ))
        );

        List<Map<String, Object>> migrations = DesktopApiClient.migrationRows(response);

        assertEquals(1, migrations.size());
        assertEquals("V4", migrations.get(0).get("version"));
        assertFalse(migrations.get(0).containsKey("backupDirectoryConfigured"));
    }

    @Test
    void buildsValidatedSimulatorPayloadWithoutSampleInputs() {
        Map<String, Object> payload = DesktopApiClient.simulatorPayload(12, List.of(
                new DesktopApiClient.SimulatorSubject("BCS301", 4, 85, true),
                new DesktopApiClient.SimulatorSubject("BMA301", 0, 0, false)));

        assertEquals(12L, payload.get("schemeVersionId"));
        List<?> subjects = (List<?>) payload.get("subjects");
        assertEquals(2, subjects.size());
        assertEquals(true, ((Map<?, ?>) subjects.get(0)).get("passed"));
        assertEquals(true, ((Map<?, ?>) subjects.get(1)).get("zeroCredit"));
        assertThrows(IllegalArgumentException.class,
                () -> DesktopApiClient.simulatorPayload(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> DesktopApiClient.simulatorPayload(12, List.of(
                new DesktopApiClient.SimulatorSubject("INVALID", Double.NaN, 85, true))));
    }

    @Test
    void studentDisplayRecordsWhitelistParentAndSelfFields() {
        Map<String, Object> response = Map.of(
                "fullName", "Student Name",
                "usn", "4KV22CS001",
                "departmentCode", "CSE",
                "currentSemester", 6,
                "guardianPhone", "private",
                "studentId", 42);

        Map<String, Object> parentRecord = DesktopApiClient.parentStudentDisplayRecord(response);
        Map<String, Object> ownRecord = DesktopApiClient.ownStudentDisplayRecord(response);

        assertEquals("Student Name", parentRecord.get("fullName"));
        assertFalse(parentRecord.containsKey("guardianPhone"));
        assertFalse(parentRecord.containsKey("studentId"));
        assertFalse(ownRecord.containsKey("guardianPhone"));
    }

    @Test
    void mentorAssignmentDisplayOmitsUnrelatedIdentifiers() {
        Map<String, Object> response = Map.of(
                "studentName", "Student Name",
                "studentUsn", "4KV22CS001",
                "assignmentType", "CLASS_MENTOR",
                "studentId", 42,
                "mentorUserId", 88);

        Map<String, Object> display = DesktopApiClient.mentorAssignmentDisplayRecord(response);

        assertEquals("Student Name", display.get("studentName"));
        assertFalse(display.containsKey("studentId"));
        assertFalse(display.containsKey("mentorUserId"));
    }

    @Test
    void parsesPagedAnnouncementFeedAndFiltersSensitiveFields() throws IOException {
        Map<String, Object> response = Map.of(
                "content", List.of(Map.of(
                        "id", 7,
                        "title", "Exam update",
                        "acknowledgementRequired", true,
                        "authorUserId", 80,
                        "collegeId", 2)),
                "page", Map.of("totalPages", 3, "totalElements", 41));

        DesktopApiClient.AnnouncementPage page = DesktopApiClient.parseAnnouncementPage(response);

        assertEquals(1, page.announcements().size());
        assertEquals("Exam update", page.announcements().get(0).get("title"));
        assertFalse(page.announcements().get(0).containsKey("authorUserId"));
        assertFalse(page.announcements().get(0).containsKey("collegeId"));
        assertEquals(3, page.totalPages());
        assertEquals(41, page.totalElements());
        assertThrows(IOException.class, () -> DesktopApiClient.parseAnnouncementPage(Map.of(
                "content", List.of("invalid"),
                "page", Map.of("totalPages", 1, "totalElements", 1))));
    }

    @Test
    void parsesAuditPageWithoutRetainingSensitivePayloads() throws IOException {
        Map<String, Object> response = Map.of(
                "content", List.of(Map.of(
                        "occurredAt", "2026-01-01T10:00:00",
                        "actorUsername", "registrar",
                        "actionType", "STUDENT_UPDATED",
                        "entityType", "Student",
                        "ipAddress", "192.0.2.1",
                        "beforeJson", "{\"private\":true}")),
                "page", Map.of("totalPages", 1, "totalElements", 1));

        DesktopApiClient.AuditPage page = DesktopApiClient.parseAuditPage(response);

        assertEquals(1, page.records().size());
        assertEquals("STUDENT_UPDATED", page.records().get(0).get("actionType"));
        assertFalse(page.records().get(0).containsKey("ipAddress"));
        assertFalse(page.records().get(0).containsKey("beforeJson"));
    }

    @Test
    void validatesInputsAndRequiresAuthForNewDesktopErpEndpoints() {
        DesktopApiClient client = new DesktopApiClient("http://localhost:8080");
        assertThrows(IllegalArgumentException.class, () -> client.changePassword("", "NewStrong#1"));
        assertThrows(IllegalStateException.class, () -> client.changePassword("Old#1", "NewStrong#1"));
        assertThrows(IllegalStateException.class, () -> client.listStaff(1L, "rao", 0, 20));
        assertThrows(IllegalStateException.class, () -> client.listStudents(1L, "4KV", 0, 20));
        assertThrows(IllegalStateException.class, () -> client.listBooks(1L, "java"));
        assertThrows(IllegalStateException.class, () -> client.listAssessments(1L, 1L));
    }
}
