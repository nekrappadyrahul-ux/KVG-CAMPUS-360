package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AnnouncementFeedViewTest {

    @Test
    void parsesPagedFeedAndOmitsAudienceAndAuthorIdentifiers() {
        Map<String, Object> response = Map.of(
                "content", List.of(Map.of(
                        "id", 18,
                        "title", "Exam timetable",
                        "message", "The timetable is available.",
                        "acknowledgementRequired", true,
                        "authorUserId", 900,
                        "collegeId", 72)),
                "page", Map.of("totalPages", 2, "totalElements", 21));

        AnnouncementFeedView.AnnouncementPage page = AnnouncementFeedView.parsePage(response);

        assertThat(page.announcements()).hasSize(1);
        assertThat(page.announcements().get(0))
                .containsEntry("title", "Exam timetable")
                .containsEntry("acknowledgementRequired", true)
                .doesNotContainKeys("authorUserId", "collegeId");
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(21);
    }

    @Test
    void rejectsMalformedAnnouncementRows() {
        Map<String, Object> response = Map.of(
                "content", List.of("invalid"),
                "page", Map.of("totalPages", 1, "totalElements", 1));

        assertThatThrownBy(() -> AnnouncementFeedView.parsePage(response))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("invalid announcement entry");
    }
}
