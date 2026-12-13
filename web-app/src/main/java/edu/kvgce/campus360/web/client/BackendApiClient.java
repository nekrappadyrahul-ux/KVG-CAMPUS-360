package edu.kvgce.campus360.web.client;

import com.vaadin.flow.server.VaadinSession;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class BackendApiClient {

    private static final String SESSION_TOKEN = "kvg_access_token";
    private static final String SESSION_USER = "kvg_username";
    private static final String SESSION_ROLES = "kvg_roles";

    private final RestClient restClient;

    public BackendApiClient(@Value("${kvg.backend.base-url:http://localhost:8080}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> login(String identifier, String password) {
        Map<String, Object> res = restClient.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("identifier", identifier, "password", password, "clientType", "WEB_VAADIN"))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        if (res != null && VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(SESSION_TOKEN, res.get("accessToken"));
            VaadinSession.getCurrent().setAttribute(SESSION_USER, identifier);
            VaadinSession.getCurrent().setAttribute(SESSION_ROLES, res.get("roles"));
        }
        return res;
    }

    public void logout() {
        String token = currentToken();
        if (token != null) {
            try {
                restClient.post().uri("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token)
                        .retrieve().toBodilessEntity();
            } catch (Exception ignored) {}
        }
        if (VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(SESSION_TOKEN, null);
            VaadinSession.getCurrent().setAttribute(SESSION_USER, null);
            VaadinSession.getCurrent().setAttribute(SESSION_ROLES, null);
        }
    }

    public boolean isAuthenticated() {
        return currentToken() != null;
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

    public Map<String, Object> getDashboardSummary() {
        return getMap("/api/v1/dashboard/summary");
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

    public List<Map<String, Object>> myNotifications() {
        return getList("/api/v1/notifications/my");
    }

    public List<Map<String, Object>> myServiceRequests() {
        return getList("/api/v1/service-requests/my");
    }

    public Map<String, Object> submitServiceRequest(Map<String, Object> payload) {
        return postMap("/api/v1/service-requests", payload);
    }

    private Map<String, Object> getMap(String uri) {
        return restClient.get().uri(uri)
                .header("Authorization", "Bearer " + requireToken())
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    private List<Map<String, Object>> getList(String uri) {
        return restClient.get().uri(uri)
                .header("Authorization", "Bearer " + requireToken())
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    private Map<String, Object> postMap(String uri, Map<String, Object> body) {
        return restClient.post().uri(uri)
                .header("Authorization", "Bearer " + requireToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    private String currentToken() {
        VaadinSession s = VaadinSession.getCurrent();
        return s != null ? (String) s.getAttribute(SESSION_TOKEN) : null;
    }

    private String requireToken() {
        String t = currentToken();
        if (t == null) {
            throw new IllegalStateException("Not authenticated");
        }
        return t;
    }
}
