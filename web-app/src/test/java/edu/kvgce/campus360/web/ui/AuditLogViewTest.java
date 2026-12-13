package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditLogViewTest {

    @Test
    void parsesPagesAndOmitsSensitiveAuditPayloadFields() {
        Map<String, Object> response = Map.of(
                "content", List.of(Map.ofEntries(
                        Map.entry("id", 1L),
                        Map.entry("occurredAt", "2026-12-13T10:00:00"),
                        Map.entry("actorUsername", "auditor"),
                        Map.entry("actionType", "STUDENT_UPDATE"),
                        Map.entry("entityType", "Student"),
                        Map.entry("approvalStatus", "COMPLETED"),
                        Map.entry("previousValueJson", "{\"phone\":\"private\"}"),
                        Map.entry("newValueJson", "{\"phone\":\"private\"}"),
                        Map.entry("ipAddress", "192.0.2.1"),
                        Map.entry("sessionId", "session-secret")
                )),
                "page", Map.of("number", 0, "size", 50, "totalPages", 1, "totalElements", 1)
        );

        AuditLogView.AuditPage page = AuditLogView.parsePage(response);

        assertThat(page.totalPages()).isEqualTo(1);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.records()).hasSize(1);
        assertThat(page.records().get(0)).containsOnlyKeys(
                "occurredAt", "actorUsername", "actionType", "entityType", "approvalStatus");
        assertThat(page.records().get(0))
                .doesNotContainKeys("previousValueJson", "newValueJson", "ipAddress", "sessionId", "id");
    }

    @Test
    void rejectsUnpagedAuditResponses() {
        assertThatThrownBy(() -> AuditLogView.parsePage(Map.of("content", List.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("paginated audit response");
    }
}
