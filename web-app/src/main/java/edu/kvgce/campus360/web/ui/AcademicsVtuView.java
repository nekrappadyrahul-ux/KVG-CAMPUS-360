package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;

@Route(value = "vtu-calculator", layout = MainLayout.class)
@PageTitle("VTU Calculator | KVG CAMPUS 360")
public class AcademicsVtuView extends VerticalLayout {

    public AcademicsVtuView(BackendApiClient apiClient) {
        setPadding(true);
        add(new H2("VTU SGPA & Credit Calculator"));

        NumberField schemeVersionId = new NumberField("Scheme Version ID");
        schemeVersionId.setValue(1d);
        TextField subjectCode = new TextField("Subject Code");
        subjectCode.setValue("BCS301");
        NumberField credits = new NumberField("Credits");
        credits.setValue(4d);
        NumberField marks = new NumberField("Total Marks (0-100)");
        marks.setValue(85d);
        Checkbox passed = new Checkbox("Passed", true);
        Span output = new Span();
        output.getStyle().set("font-weight", "bold").set("color", "#0f2d5c");

        Button calcBtn = new Button("Compute via Backend Engine", e -> {
            try {
                Map<String, Object> res = apiClient.simulateSgpa(Map.of(
                        "schemeVersionId", schemeVersionId.getValue().longValue(),
                        "subjects", List.of(Map.of(
                                "subjectCode", subjectCode.getValue(),
                                "credits", credits.getValue(),
                                "zeroCredit", credits.getValue() == 0,
                                "totalMarks", marks.getValue(),
                                "passed", passed.getValue()
                        ))
                ));
                output.setText("SGPA: " + res.get("sgpa")
                        + " | Credits Earned: " + res.get("creditsEarned")
                        + " | Verified Scheme: " + res.get("schemeVerified"));
            } catch (Exception ex) {
                Notification.show("Calculation error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        calcBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(new HorizontalLayout(schemeVersionId, subjectCode, credits, marks, passed), calcBtn, output);
    }
}
