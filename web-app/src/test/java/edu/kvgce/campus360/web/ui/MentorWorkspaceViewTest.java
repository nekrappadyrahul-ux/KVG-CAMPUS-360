package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class MentorWorkspaceViewTest {

    @Test
    void mentorDisplayRecordDoesNotExposeStudentOrStaffIdentifiers() {
        Map<String, Object> response = Map.ofEntries(
                Map.entry("id", 1L),
                Map.entry("studentId", 2L),
                Map.entry("studentName", "Student Name"),
                Map.entry("studentUsn", "KVG001"),
                Map.entry("mentorEmployeeId", 3L),
                Map.entry("mentorName", "Mentor Name"),
                Map.entry("sectionId", 4L),
                Map.entry("academicYearId", 5L),
                Map.entry("assignmentType", "PRIMARY"),
                Map.entry("effectiveFrom", "2026-06-01"),
                Map.entry("effectiveTo", "2027-05-31"),
                Map.entry("active", true)
        );

        Map<String, Object> displayRecord = MentorWorkspaceView.mentorDisplayRecord(response);

        assertThat(displayRecord).containsOnlyKeys(
                "studentName", "studentUsn", "assignmentType", "effectiveFrom", "effectiveTo", "active");
        assertThat(displayRecord).doesNotContainKeys(
                "id", "studentId", "mentorEmployeeId", "mentorName", "sectionId", "academicYearId");
    }
}
