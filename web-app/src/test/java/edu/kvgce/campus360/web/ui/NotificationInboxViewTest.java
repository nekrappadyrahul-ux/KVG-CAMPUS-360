package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationInboxViewTest {

    @Test
    void parsesBackendPagedModelForInboxAndPagination() {
        Map<String, Object> response = Map.of(
                "content", List.of(Map.of("id", 1, "title", "Attendance update")),
                "page", Map.of("number", 0, "size", 30, "totalPages", 2, "totalElements", 31)
        );

        NotificationInboxView.NotificationPage page = NotificationInboxView.parsePage(response);

        assertThat(page.notifications()).hasSize(1);
        assertThat(page.notifications().get(0)).containsEntry("title", "Attendance update");
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(31);
    }

    @Test
    void rejectsUnpagedNotificationResponses() {
        assertThatThrownBy(() -> NotificationInboxView.parsePage(Map.of("content", List.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("paginated notification response");
    }

    @Test
    void rejectsMalformedNotificationRowsInsteadOfSilentlyDroppingThem() {
        Map<String, Object> response = Map.of(
                "content", List.of("invalid"),
                "page", Map.of("totalPages", 1, "totalElements", 1)
        );

        assertThatThrownBy(() -> NotificationInboxView.parsePage(response))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("invalid notification entry");
    }
}
