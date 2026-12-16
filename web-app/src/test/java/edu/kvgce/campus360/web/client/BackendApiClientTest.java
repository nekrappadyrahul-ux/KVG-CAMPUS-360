package edu.kvgce.campus360.web.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import edu.kvgce.campus360.web.ui.LoginView;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

class BackendApiClientTest {

    @Test
    void readsRolesAndPermissionsFromNestedLoginUserProfile() {
        Map<String, Object> response = Map.of("user", Map.of(
                "username", "registrar",
                "roles", List.of("REGISTRAR"),
                "permissions", List.of("COLLEGE_MANAGE", "STUDENT_MANAGE")
        ));

        Map<String, Object> user = BackendApiClient.userProfile(response);

        assertThat(user.get("username")).isEqualTo("registrar");
        assertThat(BackendApiClient.stringList(user.get("roles"), "roles")).containsExactly("REGISTRAR");
        assertThat(BackendApiClient.stringList(user.get("permissions"), "permissions"))
                .containsExactly("COLLEGE_MANAGE", "STUDENT_MANAGE");
    }

    @Test
    void rejectsLoginResponsesWithoutUserProfile() {
        assertThatThrownBy(() -> BackendApiClient.userProfile(Map.of("accessToken", "token")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("user profile");
    }

    @Test
    void defaultsMustChangePasswordToFalseWhenUnauthenticated() {
        BackendApiClient client = new BackendApiClient("http://localhost:8080");
        assertThat(client.isAuthenticated()).isFalse();
        assertThat(client.isMustChangePassword()).isFalse();
    }

    @Test
    void describesLoginFailureStatusesClearly() {
        assertThat(LoginView.describeAuthFailure(HttpClientErrorException.create(
                HttpStatus.LOCKED, "Locked", null, null, null))).contains("locked");
        assertThat(LoginView.describeAuthFailure(HttpClientErrorException.create(
                HttpStatus.FORBIDDEN, "Forbidden", null, null, null))).contains("suspended");
        assertThat(LoginView.describeAuthFailure(HttpClientErrorException.create(
                HttpStatus.UNAUTHORIZED, "Unauthorized", null, null, null))).contains("Invalid");
    }
}
