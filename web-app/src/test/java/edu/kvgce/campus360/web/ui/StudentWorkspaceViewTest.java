package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class StudentWorkspaceViewTest {

    @Test
    void parentDisplayRecordExcludesStudentIdentifiersAndPrivateContactDetails() {
        Map<String, Object> response = Map.ofEntries(
                Map.entry("id", 41L),
                Map.entry("userId", 72L),
                Map.entry("fullName", "Student Name"),
                Map.entry("usn", "KVG001"),
                Map.entry("programmeCode", "CSE"),
                Map.entry("departmentCode", "CSE"),
                Map.entry("currentSemester", 3),
                Map.entry("currentSectionCode", "A"),
                Map.entry("studentStatus", "ACTIVE"),
                Map.entry("officialEmail", "student@example.test"),
                Map.entry("phone", "0000000000"),
                Map.entry("dateOfBirth", "2005-01-01")
        );

        Map<String, Object> displayRecord = StudentWorkspaceView.parentDisplayRecord(response);

        assertThat(displayRecord).containsOnlyKeys(
                "fullName", "usn", "programmeCode", "departmentCode", "currentSemester", "currentSectionCode",
                "studentStatus");
        assertThat(displayRecord).doesNotContainKeys("id", "userId", "officialEmail", "phone", "dateOfBirth");
    }
}
