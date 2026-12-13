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
import java.util.List;
import java.util.Map;

public class DesktopApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private volatile String accessToken;
    private volatile String username;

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

    public Map<String, Object> login(String identifier, String password) throws IOException, InterruptedException {
        Map<String, Object> res = postJson("/api/v1/auth/login", Map.of(
                "identifier", identifier,
                "password", password,
                "clientType", "DESKTOP_JAVAFX"
        ), false);
        this.accessToken = (String) res.get("accessToken");
        this.username = identifier;
        return res;
    }

    public void logout() {
        if (accessToken != null) {
            try {
                postJson("/api/v1/auth/logout", Map.of(), true);
            } catch (Exception ignored) {}
        }
        this.accessToken = null;
        this.username = null;
    }

    public Map<String, Object> getDashboardSummary() throws IOException, InterruptedException {
        return getMap("/api/v1/dashboard/summary");
    }

    public Map<String, Object> globalSearch(String query) throws IOException, InterruptedException {
        return getMap("/api/v1/search?q=" + URLEncoder.encode(query == null ? "" : query, StandardCharsets.UTF_8));
    }

    public Map<String, Object> simulateSgpa(Map<String, Object> payload) throws IOException, InterruptedException {
        return postJson("/api/v1/vtu/calculator/simulate", payload, true);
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

    private Map<String, Object> getMap(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + requireToken())
                .GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
        }
        return objectMapper.readValue(res.body(), new TypeReference<>() {});
    }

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
