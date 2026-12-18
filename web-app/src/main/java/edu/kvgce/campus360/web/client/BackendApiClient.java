package edu.kvgce.campus360.web.client;

import com.vaadin.flow.server.VaadinSession;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Service
public class BackendApiClient {

    private static final String SESSION_TOKEN = "kvg_access_token";
    private static final String SESSION_USER = "kvg_username";
    private static final String SESSION_ROLES = "kvg_roles";
    private static final String SESSION_PERMISSIONS = "kvg_permissions";
    private static final String SESSION_REFRESH_TOKEN = "kvg_refresh_token";
    private static final String SESSION_TOKEN_ID = "kvg_session_token_id";
    private static final String SESSION_MUST_CHANGE_PASSWORD = "kvg_must_change_password";

    private final RestClient restClient;

    public BackendApiClient(@Value("${kvg.backend.base-url:http://localhost:8080}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public Map<String, Object> login(String identifier, String password) {
        Map<String, Object> res = restClient.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("identifier", identifier, "password", password, "clientType", "WEB_VAADIN"))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        if (res == null) {
            throw new IllegalStateException("Backend returned an empty login response");
        }
        Map<String, Object> user = userProfile(res);
        Object accessToken = res.get("accessToken");
        Object refreshToken = res.get("refreshToken");
        Object sessionTokenId = res.get("sessionTokenId");
        Object username = user.get("username");
        List<String> roles = stringList(user.get("roles"), "roles");
        List<String> permissions = stringList(user.get("permissions"), "permissions");
        if (!(accessToken instanceof String token) || token.isBlank()
                || !(refreshToken instanceof String refresh) || refresh.isBlank()
                || !(sessionTokenId instanceof String tokenId) || tokenId.isBlank()
                || !(username instanceof String userName) || userName.isBlank()) {
            throw new IllegalStateException("Backend returned an incomplete login response");
        }
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_TOKEN, token);
            session.setAttribute(SESSION_REFRESH_TOKEN, refresh);
            session.setAttribute(SESSION_TOKEN_ID, tokenId);
            session.setAttribute(SESSION_USER, userName);
            session.setAttribute(SESSION_ROLES, roles);
            session.setAttribute(SESSION_PERMISSIONS, permissions);
            session.setAttribute(SESSION_MUST_CHANGE_PASSWORD,
                    Boolean.TRUE.equals(res.get("mustChangePassword")) || Boolean.TRUE.equals(user.get("mustChangePassword")));
        }
        return res;
    }

    public void logout() {
        String token = currentToken();
        if (token != null) {
            VaadinSession session = VaadinSession.getCurrent();
            String refreshToken = session != null ? (String) session.getAttribute(SESSION_REFRESH_TOKEN) : null;
            String tokenId = session != null ? (String) session.getAttribute(SESSION_TOKEN_ID) : null;
            try {
                if (refreshToken == null || refreshToken.isBlank()) {
                    throw new IllegalStateException("Refresh token is unavailable; backend logout could not be completed");
                }
                restClient.post().uri("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("refreshToken", refreshToken, "sessionTokenId", tokenId == null ? "" : tokenId))
                        .retrieve().toBodilessEntity();
            } finally {
                clearSession();
            }
        } else {
            clearSession();
        }
    }

    public boolean isAuthenticated() {
        return currentToken() != null;
    }

    public boolean isMustChangePassword() {
        VaadinSession s = VaadinSession.getCurrent();
        return s != null && Boolean.TRUE.equals(s.getAttribute(SESSION_MUST_CHANGE_PASSWORD));
    }

    public String currentUsername() {
        VaadinSession s = VaadinSession.getCurrent();
        return s != null ? (String) s.getAttribute(SESSION_USER) : null;
    }

    @SuppressWarnings("unchecked")
    public List<String> currentRoles() {
        VaadinSession s = VaadinSession.getCurrent();
        Object r = s != null ? s.getAttribute(SESSION_ROLES) : null;
        return r instanceof List<?> list ? list.stream().map(Object::toString).toList() : List.of();
    }

    public List<String> currentPermissions() {
        VaadinSession s = VaadinSession.getCurrent();
        Object permissions = s != null ? s.getAttribute(SESSION_PERMISSIONS) : null;
        return permissions instanceof List<?> list ? list.stream().map(Object::toString).toList() : List.of();
    }

    public boolean hasAnyPermission(String... permissionCodes) {
        List<String> permissions = currentPermissions();
        for (String permissionCode : permissionCodes) {
            if (permissions.contains(permissionCode)) {
                return true;
            }
        }
        return false;
    }

    public Map<String, Object> getDashboardSummary() {
        return getMap("/api/v1/dashboard/summary");
    }

    public Map<String, Object> getSystemHealth() {
        return getMap("/api/v1/admin/system/health");
    }

    public Map<String, Object> auditLogs(int page) {
        if (page < 0) {
            throw new IllegalArgumentException("Audit log page must not be negative");
        }
        return getMap("/api/v1/audit-logs?page=" + page + "&size=50");
    }

    public Map<String, Object> myStudentProfile() {
        return getMap("/api/v1/students/me");
    }

    public List<Map<String, Object>> linkedStudents() {
        return getList("/api/v1/students/parent/linked");
    }

    public List<Map<String, Object>> myMentees() {
        return getList("/api/v1/mentors/my-mentees");
    }

    public Map<String, Object> globalSearch(String query) {
        return getMap("/api/v1/search?q=" + query);
    }

    public List<Map<String, Object>> listSchemes() {
        return getList("/api/v1/schemes");
    }

    public List<Map<String, Object>> listSchemeVersions(Long schemeId) {
        return getList("/api/v1/schemes/" + schemeId + "/versions");
    }

    public Map<String, Object> simulateSgpa(Map<String, Object> payload) {
        return postMap("/api/v1/vtu/calculator/simulate", payload);
    }

    public List<Map<String, Object>> myLibraryIssues() {
        return getList("/api/v1/library/my-issues");
    }

    public Map<String, Object> myAnnouncements(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Announcement page or size is invalid");
        }
        return getMap("/api/v1/announcements/my-feed?page=" + page + "&size=" + size);
    }

    public Map<String, Object> markAnnouncementRead(long announcementId, boolean acknowledge) {
        if (announcementId < 1) {
            throw new IllegalArgumentException("Announcement identifier must be positive");
        }
        return postMap("/api/v1/announcements/" + announcementId + "/read?acknowledge=" + acknowledge, Map.of());
    }

    public Map<String, Object> myNotifications(int page, boolean unreadOnly) {
        if (page < 0) {
            throw new IllegalArgumentException("Notification page must not be negative");
        }
        return getMap("/api/v1/notifications?page=" + page + "&size=30&unreadOnly=" + unreadOnly);
    }

    public Map<String, Object> markNotificationRead(long notificationId) {
        Map<String, Object> response = restClient.post()
                .uri("/api/v1/notifications/" + notificationId + "/read")
                .header("Authorization", "Bearer " + requireToken())
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        if (response == null) {
            throw new IllegalStateException("Backend returned an empty notification response");
        }
        return response;
    }

    public List<Map<String, Object>> myServiceRequests() {
        return getList("/api/v1/service-requests/my");
    }

    public Map<String, Object> submitServiceRequest(Map<String, Object> payload) {
        return postMap("/api/v1/service-requests", payload);
    }

    public Map<String, Object> updateServiceRequestStatus(long ticketId, String status, Long assignedToUserId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        if (assignedToUserId != null) {
            body.put("assignedToUserId", assignedToUserId);
        }
        return executeWithRefresh(() -> restClient.patch()
                .uri("/api/v1/service-requests/" + ticketId + "/status")
                .header("Authorization", "Bearer " + requireToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {}));
    }

    public void changePassword(String currentPassword, String newPassword) {
        restClient.post().uri("/api/v1/auth/change-password")
                .header("Authorization", "Bearer " + requireToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("currentPassword", currentPassword, "newPassword", newPassword))
                .retrieve()
                .toBodilessEntity();
        VaadinSession s = VaadinSession.getCurrent();
        if (s != null) {
            s.setAttribute(SESSION_MUST_CHANGE_PASSWORD, false);
        }
    }

    public List<Map<String, Object>> listColleges() {
        return getList("/api/v1/institution/colleges");
    }

    public List<Map<String, Object>> listDepartments(long collegeId, boolean activeOnly) {
        return getList("/api/v1/institution/departments?collegeId=" + collegeId + "&activeOnly=" + activeOnly);
    }

    public Map<String, Object> createDepartment(Map<String, Object> payload) {
        return postMap("/api/v1/institution/departments", payload);
    }

    public Map<String, Object> archiveDepartment(long departmentId) {
        return postMap("/api/v1/institution/departments/" + departmentId + "/archive", Map.of());
    }

    public Map<String, Object> restoreDepartment(long departmentId) {
        return postMap("/api/v1/institution/departments/" + departmentId + "/restore", Map.of());
    }

    public List<Map<String, Object>> listProgrammes(long collegeId, boolean activeOnly) {
        return getList("/api/v1/institution/programmes?collegeId=" + collegeId + "&activeOnly=" + activeOnly);
    }

    public Map<String, Object> createProgramme(Map<String, Object> payload) {
        return postMap("/api/v1/institution/programmes", payload);
    }

    public Map<String, Object> archiveProgramme(long programmeId) {
        return postMap("/api/v1/institution/programmes/" + programmeId + "/archive", Map.of());
    }

    public Map<String, Object> restoreProgramme(long programmeId) {
        return postMap("/api/v1/institution/programmes/" + programmeId + "/restore", Map.of());
    }

    public List<Map<String, Object>> listAcademicYears(long collegeId) {
        return getList("/api/v1/institution/academic-years?collegeId=" + collegeId);
    }

    public Map<String, Object> createAcademicYear(Map<String, Object> payload) {
        return postMap("/api/v1/institution/academic-years", payload);
    }

    public Map<String, Object> setCurrentAcademicYear(long academicYearId) {
        return postMap("/api/v1/institution/academic-years/" + academicYearId + "/set-current", Map.of());
    }

    public List<Map<String, Object>> listSemesters(long academicYearId) {
        return getList("/api/v1/institution/semesters?academicYearId=" + academicYearId);
    }

    public Map<String, Object> createSemester(Map<String, Object> payload) {
        return postMap("/api/v1/institution/semesters", payload);
    }

    public List<Map<String, Object>> listSections(long departmentId, long academicYearId) {
        return getList("/api/v1/institution/sections?departmentId=" + departmentId + "&academicYearId=" + academicYearId);
    }

    public Map<String, Object> createSection(Map<String, Object> payload) {
        return postMap("/api/v1/institution/sections", payload);
    }

    public Map<String, Object> listStaff(long collegeId, String query, int page, int size) {
        String q = (query == null || query.isBlank()) ? "" : "&query=" + query.trim();
        return getMap("/api/v1/staff?collegeId=" + collegeId + "&page=" + page + "&size=" + size + q);
    }

    public Map<String, Object> onboardStaff(Map<String, Object> payload) {
        return postMap("/api/v1/staff", payload);
    }

    public List<Map<String, Object>> listDesignations(long collegeId) {
        return getList("/api/v1/staff/designations?collegeId=" + collegeId);
    }

    public List<Map<String, Object>> getOrgHierarchy(long collegeId) {
        return getList("/api/v1/staff/hierarchy?collegeId=" + collegeId);
    }

    public List<Map<String, Object>> listHodAppointments(long departmentId) {
        return getList("/api/v1/staff/hod-appointments?departmentId=" + departmentId);
    }

    public Map<String, Object> proposeHodAppointment(Map<String, Object> payload) {
        return postMap("/api/v1/staff/hod-appointments", payload);
    }

    public Map<String, Object> approveHodAppointment(long id, String remarks) {
        return postMap("/api/v1/staff/hod-appointments/" + id + "/approve",
                Map.of("remarks", remarks == null ? "Approved" : remarks));
    }

    public Map<String, Object> rejectHodAppointment(long id, String remarks) {
        return postMap("/api/v1/staff/hod-appointments/" + id + "/reject",
                Map.of("remarks", remarks == null ? "Rejected" : remarks));
    }

    public Map<String, Object> listStudents(long collegeId, String query, int page, int size) {
        String q = (query == null || query.isBlank()) ? "" : "&query=" + query.trim();
        return getMap("/api/v1/students?collegeId=" + collegeId + "&page=" + page + "&size=" + size + q);
    }

    public Map<String, Object> registerStudent(Map<String, Object> payload) {
        return postMap("/api/v1/students", payload);
    }

    public Map<String, Object> assignUsn(long studentId, String usn) {
        return postMap("/api/v1/students/" + studentId + "/usn", Map.of("usn", usn));
    }

    public Map<String, Object> linkGuardian(long studentId, Map<String, Object> payload) {
        return postMap("/api/v1/students/" + studentId + "/guardians", payload);
    }

    public Map<String, Object> assignMentor(Map<String, Object> payload) {
        return postMap("/api/v1/mentors/assignments", payload);
    }

    public List<Map<String, Object>> getSectionTimetable(long sectionId) {
        return getList("/api/v1/timetable/sections/" + sectionId);
    }

    public Map<String, Object> createTimetableSlot(Map<String, Object> payload) {
        return postMap("/api/v1/timetable/slots", payload);
    }

    public Map<String, Object> markSessionAttendance(Map<String, Object> payload) {
        return postMap("/api/v1/attendance/sessions", payload);
    }

    public Map<String, Object> decideAttendanceCorrection(long correctionId, String decision, String remarks) {
        return postMap("/api/v1/attendance/corrections/" + correctionId + "/decide",
                Map.of("decision", decision, "remarks", remarks == null ? "" : remarks));
    }

    public List<Map<String, Object>> listAssessments(long sectionId, long semesterId) {
        return getList("/api/v1/assessments?sectionId=" + sectionId + "&semesterId=" + semesterId);
    }

    public Map<String, Object> createAssessment(Map<String, Object> payload) {
        return postMap("/api/v1/assessments", payload);
    }

    public Map<String, Object> lockAssessment(long assessmentId) {
        return postMap("/api/v1/assessments/" + assessmentId + "/lock", Map.of());
    }

    public Map<String, Object> reopenAssessment(long assessmentId, String reason) {
        return postMap("/api/v1/assessments/" + assessmentId + "/reopen", Map.of("reason", reason));
    }

    public List<Map<String, Object>> listExamSessions(long collegeId) {
        return getList("/api/v1/examinations/sessions?collegeId=" + collegeId);
    }

    public Map<String, Object> createExamSession(Map<String, Object> payload) {
        return postMap("/api/v1/examinations/sessions", payload);
    }

    public Map<String, Object> issueHallTicket(long sessionId, long studentId) {
        return postMap("/api/v1/examinations/sessions/" + sessionId + "/students/" + studentId + "/hall-ticket", Map.of());
    }

    public List<Map<String, Object>> getStudentInvoices(long studentId) {
        return getList("/api/v1/finance/students/" + studentId + "/invoices");
    }

    public Map<String, Object> createInvoice(Map<String, Object> payload) {
        return postMap("/api/v1/finance/invoices", payload);
    }

    public Map<String, Object> recordPayment(Map<String, Object> payload) {
        return postMap("/api/v1/finance/payments", payload);
    }

    public List<Map<String, Object>> listHostels(long collegeId) {
        return getList("/api/v1/hostels?collegeId=" + collegeId);
    }

    public Map<String, Object> createHostel(Map<String, Object> payload) {
        return postMap("/api/v1/hostels", payload);
    }

    public List<Map<String, Object>> listBooks(long collegeId, String query) {
        String q = (query == null || query.isBlank()) ? "" : "&query=" + query.trim();
        return getList("/api/v1/library/books?collegeId=" + collegeId + q);
    }

    public Map<String, Object> addBook(Map<String, Object> payload) {
        return postMap("/api/v1/library/books", payload);
    }

    public List<Map<String, Object>> listLabEquipment(long laboratoryId) {
        return getList("/api/v1/laboratories/equipment?laboratoryId=" + laboratoryId);
    }

    public List<Map<String, Object>> listPlacementDrives(long academicYearId) {
        return getList("/api/v1/campus/placements/drives?academicYearId=" + academicYearId);
    }

    public Map<String, Object> previewAnnouncementAudience(long collegeId, List<Map<String, Object>> targets) {
        Map<String, Object> response = restClient.post()
                .uri("/api/v1/announcements/preview-audience?collegeId=" + collegeId)
                .header("Authorization", "Bearer " + requireToken())
                .body(targets)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        return response == null ? Map.of() : response;
    }

    public Map<String, Object> createAnnouncement(Map<String, Object> payload) {
        return postMap("/api/v1/announcements", payload);
    }

    public Map<String, Object> generateReportCard(Map<String, Object> payload) {
        return postMap("/api/v1/reports/cards", payload);
    }

    public Map<String, Object> shareReportViaWhatsApp(long documentId, Map<String, Object> payload) {
        return postMap("/api/v1/reports/documents/" + documentId + "/share-whatsapp", payload);
    }

    public byte[] downloadReportPdf(long documentId) {
        byte[] bytes = restClient.get()
                .uri("/api/v1/reports/documents/" + documentId + "/download")
                .header("Authorization", "Bearer " + requireToken())
                .retrieve()
                .body(byte[].class);
        if (bytes == null) {
            throw new IllegalStateException("Empty PDF response from backend");
        }
        return bytes;
    }

    private Map<String, Object> getMap(String uri) {
        return executeWithRefresh(() -> {
            Map<String, Object> response = restClient.get().uri(uri)
                    .header("Authorization", "Bearer " + requireToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (response == null) {
                throw new IllegalStateException("Backend returned an empty response");
            }
            return response;
        });
    }

    private List<Map<String, Object>> getList(String uri) {
        return executeWithRefresh(() -> {
            List<Map<String, Object>> response = restClient.get().uri(uri)
                    .header("Authorization", "Bearer " + requireToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            if (response == null) {
                throw new IllegalStateException("Backend returned an empty response");
            }
            return response;
        });
    }

    private Map<String, Object> postMap(String uri, Map<String, Object> body) {
        return executeWithRefresh(() -> restClient.post().uri(uri)
                .header("Authorization", "Bearer " + requireToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {}));
    }

    private <T> T executeWithRefresh(java.util.function.Supplier<T> call) {
        try {
            return call.get();
        } catch (HttpClientErrorException.Unauthorized ex) {
            if (refreshAccessToken()) {
                return call.get();
            }
            clearSession();
            throw ex;
        }
    }

    private boolean refreshAccessToken() {
        VaadinSession session = VaadinSession.getCurrent();
        String refresh = session != null ? (String) session.getAttribute(SESSION_REFRESH_TOKEN) : null;
        if (refresh == null || refresh.isBlank()) {
            return false;
        }
        try {
            Map<String, Object> res = restClient.post().uri("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("refreshToken", refresh))
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (res == null) {
                return false;
            }
            Object newAccess = res.get("accessToken");
            Object newRefresh = res.get("refreshToken");
            if (newAccess instanceof String token && !token.isBlank()
                    && newRefresh instanceof String nextRefresh && !nextRefresh.isBlank()) {
                session.setAttribute(SESSION_TOKEN, token);
                session.setAttribute(SESSION_REFRESH_TOKEN, nextRefresh);
                return true;
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String currentToken() {
        VaadinSession s = VaadinSession.getCurrent();
        return s != null ? (String) s.getAttribute(SESSION_TOKEN) : null;
    }

    static Map<String, Object> userProfile(Map<String, Object> response) {
        Object user = response.get("user");
        if (!(user instanceof Map<?, ?> profile)) {
            throw new IllegalStateException("Backend login response does not contain a user profile");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        profile.forEach((key, value) -> {
            if (key instanceof String field) {
                values.put(field, value);
            }
        });
        return values;
    }

    static List<String> stringList(Object value, String field) {
        if (!(value instanceof Collection<?> values)) {
            throw new IllegalStateException("Backend user profile does not contain " + field);
        }
        return values.stream().map(Object::toString).toList();
    }

    private void clearSession() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_TOKEN, null);
            session.setAttribute(SESSION_REFRESH_TOKEN, null);
            session.setAttribute(SESSION_TOKEN_ID, null);
            session.setAttribute(SESSION_USER, null);
            session.setAttribute(SESSION_ROLES, null);
            session.setAttribute(SESSION_PERMISSIONS, null);
        }
    }

    private String requireToken() {
        String t = currentToken();
        if (t == null) {
            throw new IllegalStateException("Not authenticated");
        }
        return t;
    }
}
