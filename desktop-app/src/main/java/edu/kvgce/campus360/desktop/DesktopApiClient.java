package edu.kvgce.campus360.desktop;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DesktopApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private volatile String accessToken;
    private volatile String username;
    private volatile String refreshToken;
    private volatile String sessionTokenId;
    private volatile List<String> roles = List.of();
    private volatile List<String> permissions = List.of();

    public DesktopApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    public boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public String getUsername() {
        return username;
    }

    public List<String> getRoles() {
        return roles;
    }

    public boolean hasAnyPermission(String... permissionCodes) {
        for (String code : permissionCodes) {
            if (permissions.contains(code)) {
                return true;
            }
        }
        return false;
    }

    public Map<String, Object> login(String identifier, String password) throws IOException, InterruptedException {
        Map<String, Object> res = postJson("/api/v1/auth/login", Map.of(
                "identifier", identifier,
                "password", password,
                "clientType", "DESKTOP_JAVAFX"
        ), false);
        Map<String, Object> user = userProfile(res);
        Object access = res.get("accessToken");
        Object refresh = res.get("refreshToken");
        Object tokenId = res.get("sessionTokenId");
        Object userName = user.get("username");
        if (!(access instanceof String accessValue) || accessValue.isBlank()
                || !(refresh instanceof String refreshValue) || refreshValue.isBlank()
                || !(tokenId instanceof String tokenIdValue) || tokenIdValue.isBlank()
                || !(userName instanceof String usernameValue) || usernameValue.isBlank()) {
            throw new IOException("Backend returned an incomplete login response");
        }
        List<String> assignedRoles = stringList(user.get("roles"), "roles");
        List<String> assignedPermissions = stringList(user.get("permissions"), "permissions");
        this.accessToken = accessValue;
        this.refreshToken = refreshValue;
        this.sessionTokenId = tokenIdValue;
        this.username = usernameValue;
        this.roles = assignedRoles;
        this.permissions = assignedPermissions;
        return res;
    }

    public void logout() throws IOException, InterruptedException {
        if (accessToken == null) {
            clearSession();
            return;
        }
        try {
            if (refreshToken == null || refreshToken.isBlank()) {
                throw new IOException("Refresh token is unavailable; backend logout could not be completed");
            }
            postJson("/api/v1/auth/logout", Map.of(
                    "refreshToken", refreshToken,
                    "sessionTokenId", sessionTokenId == null ? "" : sessionTokenId
            ), true);
        } finally {
            clearSession();
        }
    }

    public NotificationPage myNotifications(int page, boolean unreadOnly) throws IOException, InterruptedException {
        if (page < 0) {
            throw new IllegalArgumentException("Notification page must not be negative");
        }
        Map<String, Object> response = getMap("/api/v1/notifications?page=" + page
                + "&size=30&unreadOnly=" + unreadOnly);
        return parseNotificationPage(response);
    }

    public Map<String, Object> myStudentProfile() throws IOException, InterruptedException {
        return getMap("/api/v1/students/me");
    }

    public List<Map<String, Object>> linkedStudents() throws IOException, InterruptedException {
        return getList("/api/v1/students/parent/linked");
    }

    public List<Map<String, Object>> myMentees() throws IOException, InterruptedException {
        return getList("/api/v1/mentors/my-mentees");
    }

    public AnnouncementPage myAnnouncements(int page, int size) throws IOException, InterruptedException {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Announcement page or size is invalid");
        }
        return parseAnnouncementPage(getMap("/api/v1/announcements/my-feed?page=" + page + "&size=" + size));
    }

    public AuditPage auditLogs(int page) throws IOException, InterruptedException {
        if (page < 0) {
            throw new IllegalArgumentException("Audit log page must not be negative");
        }
        return parseAuditPage(getMap("/api/v1/audit-logs?page=" + page + "&size=50"));
    }

    public Map<String, Object> markAnnouncementRead(long announcementId, boolean acknowledge)
            throws IOException, InterruptedException {
        if (announcementId < 1) {
            throw new IllegalArgumentException("Announcement identifier must be positive");
        }
        return postJson("/api/v1/announcements/" + announcementId + "/read?acknowledge=" + acknowledge,
                Map.of(), true);
    }

    public Map<String, Object> markNotificationRead(long notificationId) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/notifications/" + notificationId + "/read"))
                .header("Authorization", "Bearer " + requireToken())
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        if (res.body() == null || res.body().isBlank()) {
            throw new IOException("Backend returned an empty notification response");
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

    private void clearSession() {
        this.accessToken = null;
        this.refreshToken = null;
        this.sessionTokenId = null;
        this.username = null;
        this.roles = List.of();
        this.permissions = List.of();
    }

    public Map<String, Object> getDashboardSummary() throws IOException, InterruptedException {
        return getMap("/api/v1/dashboard/summary");
    }

    public Map<String, Object> getSystemHealth() throws IOException, InterruptedException {
        return getMap("/api/v1/admin/system/health");
    }

    public Map<String, Object> globalSearch(String query) throws IOException, InterruptedException {
        return getMap("/api/v1/search?q=" + URLEncoder.encode(query == null ? "" : query, StandardCharsets.UTF_8));
    }

    public Map<String, Object> simulateSgpa(Map<String, Object> payload) throws IOException, InterruptedException {
        return postJson("/api/v1/vtu/calculator/simulate", payload, true);
    }

    public List<Map<String, Object>> listSchemes() throws IOException, InterruptedException {
        return getList("/api/v1/schemes");
    }

    public List<Map<String, Object>> listSchemeVersions(long schemeId) throws IOException, InterruptedException {
        return getList("/api/v1/schemes/" + schemeId + "/versions");
    }

    public List<Map<String, Object>> myServiceRequests() throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/service-requests/my"))
                .header("Authorization", "Bearer " + requireToken())
                .GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

    public Map<String, Object> submitServiceRequest(Map<String, Object> payload) throws IOException, InterruptedException {
        return postJson("/api/v1/service-requests", payload, true);
    }

    public List<Map<String, Object>> getSectionTimetable(long sectionId) throws IOException, InterruptedException {
        return getList("/api/v1/timetable/sections/" + sectionId);
    }

    public List<Map<String, Object>> myLibraryIssues() throws IOException, InterruptedException {
        return getList("/api/v1/library/my-issues");
    }

    public List<Map<String, Object>> listExamSessions(long collegeId) throws IOException, InterruptedException {
        return getList("/api/v1/examinations/sessions?collegeId=" + collegeId);
    }

    public List<Map<String, Object>> getStudentInvoices(long studentId) throws IOException, InterruptedException {
        return getList("/api/v1/finance/students/" + studentId + "/invoices");
    }

    public void changePassword(String currentPassword, String newPassword) throws IOException, InterruptedException {
        if (currentPassword == null || currentPassword.isBlank() || newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Current and new password are required");
        }
        postJson("/api/v1/auth/change-password", Map.of(
                "currentPassword", currentPassword,
                "newPassword", newPassword
        ), true);
    }

    public Map<String, Object> listStaff(long collegeId, String query, int page, int size)
            throws IOException, InterruptedException {
        String q = (query == null || query.isBlank()) ? ""
                : "&query=" + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        return getMap("/api/v1/staff?collegeId=" + collegeId + "&page=" + page + "&size=" + size + q);
    }

    public Map<String, Object> listStudents(long collegeId, String query, int page, int size)
            throws IOException, InterruptedException {
        String q = (query == null || query.isBlank()) ? ""
                : "&query=" + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        return getMap("/api/v1/students?collegeId=" + collegeId + "&page=" + page + "&size=" + size + q);
    }

    public Map<String, Object> markSessionAttendance(Map<String, Object> payload)
            throws IOException, InterruptedException {
        return postJson("/api/v1/attendance/sessions", payload, true);
    }

    public List<Map<String, Object>> listAssessments(long sectionId, long semesterId)
            throws IOException, InterruptedException {
        return getList("/api/v1/assessments?sectionId=" + sectionId + "&semesterId=" + semesterId);
    }

    public Map<String, Object> lockAssessment(long assessmentId) throws IOException, InterruptedException {
        return postJson("/api/v1/assessments/" + assessmentId + "/lock", Map.of(), true);
    }

    public Map<String, Object> issueHallTicket(long sessionId, long studentId)
            throws IOException, InterruptedException {
        return postJson("/api/v1/examinations/sessions/" + sessionId + "/students/" + studentId + "/hall-ticket",
                Map.of(), true);
    }

    public Map<String, Object> recordPayment(Map<String, Object> payload)
            throws IOException, InterruptedException {
        return postJson("/api/v1/finance/payments", payload, true);
    }

    public List<Map<String, Object>> listBooks(long collegeId, String query)
            throws IOException, InterruptedException {
        String q = (query == null || query.isBlank()) ? ""
                : "&query=" + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        return getList("/api/v1/library/books?collegeId=" + collegeId + q);
    }


    private Map<String, Object> getMap(String path) throws IOException, InterruptedException {
        HttpResponse<String> res = sendGetWithRefresh(path);
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

    private List<Map<String, Object>> getList(String path) throws IOException, InterruptedException {
        HttpResponse<String> res = sendGetWithRefresh(path);
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

    private HttpResponse<String> sendGetWithRefresh(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + requireToken())
                .GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 401 && refreshAccessToken()) {
            HttpRequest retry = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("Authorization", "Bearer " + requireToken())
                    .GET().build();
            res = httpClient.send(retry, HttpResponse.BodyHandlers.ofString());
        }
        return res;
    }

    private synchronized boolean refreshAccessToken() {
        if (refreshToken == null || refreshToken.isBlank()) {
            return false;
        }
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/v1/auth/refresh"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                Map<String, Object> body = objectMapper.readValue(res.body(), new TypeReference<>() {});
                Object nextAccess = body.get("accessToken");
                Object nextRefresh = body.get("refreshToken");
                if (nextAccess instanceof String a && !a.isBlank()
                        && nextRefresh instanceof String r && !r.isBlank()) {
                    this.accessToken = a;
                    this.refreshToken = r;
                    return true;
                }
            }
        } catch (Exception ignored) {
            return false;
        }
        clearSession();
        return false;
    }

    static Map<String, Object> userProfile(Map<String, Object> response) throws IOException {
        Object user = response.get("user");
        if (!(user instanceof Map<?, ?> profile)) {
            throw new IOException("Backend login response does not contain a user profile");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        profile.forEach((key, value) -> {
            if (key instanceof String field) {
                values.put(field, value);
            }
        });
        return values;
    }

    static List<String> stringList(Object value, String field) throws IOException {
        if (!(value instanceof Collection<?> values)) {
            throw new IOException("Backend user profile does not contain " + field);
        }
        List<String> strings = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof String text) || text.isBlank()) {
                throw new IOException("Backend user profile contains an invalid " + field + " entry");
            }
            strings.add(text);
        }
        return List.copyOf(strings);
    }

    static NotificationPage parseNotificationPage(Map<String, Object> response) throws IOException {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IOException("Backend returned an invalid paginated notification response");
        }
        List<Map<String, Object>> notifications = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> fields)) {
                throw new IOException("Backend returned an invalid notification entry");
            }
            Map<String, Object> notification = new LinkedHashMap<>();
            fields.forEach((key, value) -> {
                if (key instanceof String field) {
                    notification.put(field, value);
                }
            });
            notifications.add(notification);
        }
        return new NotificationPage(List.copyOf(notifications), pages.intValue(), totalElements.longValue());
    }

    static List<Map<String, Object>> migrationRows(Map<String, Object> response) throws IOException {
        Object value = response.get("recentMigrations");
        if (!(value instanceof List<?> rows)) {
            throw new IOException("Backend returned an invalid migration list");
        }
        List<Map<String, Object>> migrations = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> fields)) {
                throw new IOException("Backend returned an invalid migration entry");
            }
            Map<String, Object> migration = new LinkedHashMap<>();
            for (String field : List.of("version", "description", "installed_on", "success")) {
                if (fields.containsKey(field)) {
                    migration.put(field, fields.get(field));
                }
            }
            migrations.add(migration);
        }
        return List.copyOf(migrations);
    }

    static Map<String, Object> simulatorPayload(long schemeVersionId, List<SimulatorSubject> subjects) {
        if (schemeVersionId < 1 || subjects == null || subjects.isEmpty()) {
            throw new IllegalArgumentException("A valid scheme version and at least one subject are required");
        }
        List<Map<String, Object>> values = subjects.stream().map(subject -> {
            if (subject.subjectCode() == null || subject.subjectCode().isBlank()
                    || !Double.isFinite(subject.credits()) || subject.credits() < 0 || subject.credits() > 20
                    || !Double.isFinite(subject.totalMarks()) || subject.totalMarks() < 0 || subject.totalMarks() > 100) {
                throw new IllegalArgumentException("Subject inputs are outside simulator limits");
            }
            return Map.<String, Object>of(
                    "subjectCode", subject.subjectCode().trim(),
                    "credits", subject.credits(),
                    "zeroCredit", subject.credits() == 0,
                    "totalMarks", subject.totalMarks(),
                    "passed", subject.passed());
        }).toList();
        return Map.of("schemeVersionId", schemeVersionId, "subjects", values);
    }

    static Map<String, Object> ownStudentDisplayRecord(Map<String, Object> student) {
        return selectFields(student, List.of("fullName", "admissionNumber", "usn", "departmentCode",
                "programmeCode", "schemeCode", "admissionYear", "currentSemester", "currentSectionCode",
                "studentStatus", "hostelResident"));
    }

    static Map<String, Object> parentStudentDisplayRecord(Map<String, Object> student) {
        return selectFields(student, List.of("fullName", "usn", "programmeCode", "departmentCode",
                "currentSemester", "currentSectionCode", "studentStatus"));
    }

    static Map<String, Object> mentorAssignmentDisplayRecord(Map<String, Object> assignment) {
        return selectFields(assignment, List.of("studentName", "studentUsn", "assignmentType",
                "effectiveFrom", "effectiveTo", "active"));
    }

    static AnnouncementPage parseAnnouncementPage(Map<String, Object> response) throws IOException {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IOException("Backend returned an invalid paginated announcement response");
        }
        List<Map<String, Object>> announcements = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> values)) {
                throw new IOException("Backend returned an invalid announcement entry");
            }
            Map<String, Object> source = new LinkedHashMap<>();
            values.forEach((key, value) -> {
                if (key instanceof String field) {
                    source.put(field, value);
                }
            });
            announcements.add(selectFields(source, List.of("id", "title", "message", "category", "priority",
                    "pinned", "acknowledgementRequired", "publishAt", "readAt", "acknowledgedAt")));
        }
        return new AnnouncementPage(List.copyOf(announcements), pages.intValue(), totalElements.longValue());
    }

    static AuditPage parseAuditPage(Map<String, Object> response) throws IOException {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IOException("Backend returned an invalid paginated audit response");
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> values)) {
                throw new IOException("Backend returned an invalid audit entry");
            }
            Map<String, Object> source = new LinkedHashMap<>();
            values.forEach((key, value) -> {
                if (key instanceof String field) {
                    source.put(field, value);
                }
            });
            records.add(selectFields(source,
                    List.of("occurredAt", "actorUsername", "actionType", "entityType", "approvalStatus")));
        }
        return new AuditPage(List.copyOf(records), pages.intValue(), totalElements.longValue());
    }

    private static Map<String, Object> selectFields(Map<String, Object> source, List<String> fields) {
        Map<String, Object> selected = new LinkedHashMap<>();
        fields.forEach(field -> {
            if (source.containsKey(field)) {
                selected.put(field, source.get(field));
            }
        });
        return Collections.unmodifiableMap(selected);
    }

    record NotificationPage(List<Map<String, Object>> notifications, int totalPages, long totalElements) {}

    record AnnouncementPage(List<Map<String, Object>> announcements, int totalPages, long totalElements) {}

    record AuditPage(List<Map<String, Object>> records, int totalPages, long totalElements) {}

    record SimulatorSubject(String subjectCode, double credits, double totalMarks, boolean passed) {}

    private Map<String, Object> postJson(String path, Map<String, Object> body, boolean auth)
            throws IOException, InterruptedException {
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
        if (auth) {
            b.header("Authorization", "Bearer " + requireToken());
        }
        HttpResponse<String> res = httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (auth && res.statusCode() == 401 && refreshAccessToken()) {
            HttpRequest retry = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + requireToken())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            res = httpClient.send(retry, HttpResponse.BodyHandlers.ofString());
        }
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        if (res.body() == null || res.body().isBlank()) {
            return Map.of();
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

    private String requireToken() {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Not authenticated");
        }
        return accessToken;
    }
}
