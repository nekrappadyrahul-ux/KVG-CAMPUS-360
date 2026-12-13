package edu.kvgce.campus360.web.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AcademicsVtuViewTest {

    @Test
    void buildsSimulatorPayloadFromSelectedSchemeAndEnteredSubjects() {
        Map<String, Object> payload = AcademicsVtuView.simulatorPayload(19, List.of(
                new AcademicsVtuView.SimulatorSubject("BCS301", 4, 85, true),
                new AcademicsVtuView.SimulatorSubject("BXX302", 0, 60, false)
        ));

        assertThat(payload.get("schemeVersionId")).isEqualTo(19L);
        assertThat(payload.get("subjects")).isEqualTo(List.of(
                Map.of("subjectCode", "BCS301", "credits", 4.0, "zeroCredit", false,
                        "totalMarks", 85.0, "passed", true),
                Map.of("subjectCode", "BXX302", "credits", 0.0, "zeroCredit", true,
                        "totalMarks", 60.0, "passed", false)
        ));
    }

    @Test
    void rejectsInvalidSchemeOrSimulatorInputs() {
        assertThatThrownBy(() -> AcademicsVtuView.simulatorPayload(0, List.of(
                new AcademicsVtuView.SimulatorSubject("BCS301", 4, 85, true))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AcademicsVtuView.simulatorPayload(19, List.of(
                new AcademicsVtuView.SimulatorSubject("BCS301", 21, 85, true))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
