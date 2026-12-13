package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "vtu-calculator", layout = MainLayout.class)
@PageTitle("VTU Calculator | KVG CAMPUS 360")
public class AcademicsVtuView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final ComboBox<Map<String, Object>> scheme = new ComboBox<>("VTU Scheme");
    private final ComboBox<Map<String, Object>> schemeVersion = new ComboBox<>("Scheme version");
    private final TextField subjectCode = new TextField("Subject code");
    private final NumberField credits = new NumberField("Credits (0–20)");
    private final NumberField marks = new NumberField("Total marks (0–100)");
    private final Checkbox passed = new Checkbox("Passed");
    private final Span status = new Span();
    private final Span result = new Span();
    private final Grid<SimulatorSubject> subjects = new Grid<>();
    private final Grid<Map<String, Object>> breakdown = new Grid<>();
    private final List<SimulatorSubject> inputSubjects = new ArrayList<>();

    public AcademicsVtuView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        getStyle().set("background", "#f7f9fc");
        add(new H2("VTU SGPA Calculator"));

        scheme.setItemLabelGenerator(row -> text(row.get("code")) + " · " + text(row.get("name"))
                + (Boolean.FALSE.equals(row.get("active")) ? " (inactive)" : ""));
        schemeVersion.setItemLabelGenerator(row -> text(row.get("versionCode")) + " · "
                + text(row.get("verificationStatus")));
        scheme.setWidth("320px");
        schemeVersion.setWidth("300px");
        scheme.addValueChangeListener(event -> loadVersions(event.getValue()));

        subjectCode.setMaxLength(32);
        subjectCode.setRequiredIndicatorVisible(true);
        credits.setMin(0);
        credits.setMax(20);
        credits.setStep(0.5);
        credits.setRequiredIndicatorVisible(true);
        marks.setMin(0);
        marks.setMax(100);
        marks.setStep(0.5);
        marks.setRequiredIndicatorVisible(true);

        subjects.addColumn(SimulatorSubject::subjectCode).setHeader("Subject").setAutoWidth(true);
        subjects.addColumn(SimulatorSubject::credits).setHeader("Credits").setAutoWidth(true);
        subjects.addColumn(SimulatorSubject::totalMarks).setHeader("Marks").setAutoWidth(true);
        subjects.addColumn(SimulatorSubject::passed).setHeader("Passed").setAutoWidth(true);
        subjects.addComponentColumn(row -> new Button("Remove", event -> removeSubject(row)))
                .setHeader("").setAutoWidth(true);
        subjects.setWidthFull();

        breakdown.addColumn(row -> text(row.get("subjectCode"))).setHeader("Subject").setAutoWidth(true);
        breakdown.addColumn(row -> text(row.get("credits"))).setHeader("Credits").setAutoWidth(true);
        breakdown.addColumn(row -> text(row.get("totalMarks"))).setHeader("Marks").setAutoWidth(true);
        breakdown.addColumn(row -> text(row.get("gradeLetter"))).setHeader("Grade").setAutoWidth(true);
        breakdown.addColumn(row -> text(row.get("gradePoint"))).setHeader("Grade points").setAutoWidth(true);
        breakdown.addColumn(row -> text(row.get("status"))).setHeader("Status").setAutoWidth(true);
        breakdown.setWidthFull();

        Button addSubject = new Button("Add subject", event -> addSubject());
        Button calculate = new Button("Calculate SGPA", event -> calculate());
        calculate.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button refreshSchemes = new Button("Reload schemes", event -> loadSchemes());

        FlexLayout selectors = new FlexLayout(scheme, schemeVersion, refreshSchemes);
        selectors.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        selectors.getStyle().set("gap", "12px");
        FlexLayout subjectForm = new FlexLayout(subjectCode, credits, marks, passed, addSubject);
        subjectForm.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        subjectForm.setAlignItems(Alignment.END);
        subjectForm.getStyle().set("gap", "12px");

        add(selectors, status, new H3("Subjects to calculate"), subjectForm, subjects,
                calculate, result, new H3("Backend calculation breakdown"), breakdown);
        loadSchemes();
    }

    private void loadSchemes() {
        status.setText("Loading schemes...");
        try {
            List<Map<String, Object>> availableSchemes = apiClient.listSchemes();
            scheme.setItems(availableSchemes);
            status.setText(availableSchemes.isEmpty()
                    ? "No VTU schemes are available from the backend."
                    : availableSchemes.size() + " scheme(s) loaded from the backend.");
        } catch (RestClientException | IllegalStateException ex) {
            scheme.setItems(List.of());
            status.setText("VTU schemes could not be loaded.");
            Notification.show("VTU schemes could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void loadVersions(Map<String, Object> selectedScheme) {
        schemeVersion.setItems(List.of());
        schemeVersion.clear();
        if (selectedScheme == null || !(selectedScheme.get("id") instanceof Number id)) {
            return;
        }
        try {
            schemeVersion.setItems(apiClient.listSchemeVersions(id.longValue()));
        } catch (RestClientException | IllegalStateException ex) {
            Notification.show("Scheme versions could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void addSubject() {
        String code = subjectCode.getValue() == null ? "" : subjectCode.getValue().trim();
        Double creditValue = credits.getValue();
        Double markValue = marks.getValue();
        if (code.isBlank() || code.length() > 32 || creditValue == null || creditValue < 0 || creditValue > 20
                || markValue == null || markValue < 0 || markValue > 100) {
            Notification.show("Enter a subject code, credits from 0 to 20, and marks from 0 to 100.",
                    4000, Notification.Position.TOP_CENTER);
            return;
        }
        inputSubjects.add(new SimulatorSubject(code, creditValue, markValue, passed.getValue()));
        subjects.setItems(List.copyOf(inputSubjects));
        subjectCode.clear();
        credits.clear();
        marks.clear();
        passed.clear();
        result.setText("");
        breakdown.setItems(List.of());
    }

    private void removeSubject(SimulatorSubject subject) {
        inputSubjects.remove(subject);
        subjects.setItems(List.copyOf(inputSubjects));
        result.setText("");
        breakdown.setItems(List.of());
    }

    private void calculate() {
        Map<String, Object> selectedVersion = schemeVersion.getValue();
        if (selectedVersion == null || !(selectedVersion.get("id") instanceof Number versionId)
                || inputSubjects.isEmpty()) {
            Notification.show("Select a scheme version and add at least one subject.",
                    4000, Notification.Position.TOP_CENTER);
            return;
        }
        try {
            Map<String, Object> payload = simulatorPayload(versionId.longValue(), inputSubjects);
            Map<String, Object> response = apiClient.simulateSgpa(payload);
            result.setText("SGPA: " + text(response.get("sgpa"))
                    + " · Credits earned: " + text(response.get("creditsEarned"))
                    + " · Verified scheme: " + text(response.get("schemeVerified")));
            breakdown.setItems(breakdownRows(response.get("breakdown")));
        } catch (RestClientException | IllegalStateException ex) {
            result.setText("Calculation could not be completed.");
            breakdown.setItems(List.of());
            Notification.show("VTU calculation failed. Check the entered subjects and try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private static List<Map<String, Object>> breakdownRows(Object value) {
        if (!(value instanceof List<?> rows)) {
            throw new IllegalStateException("Backend returned an invalid SGPA breakdown");
        }
        List<Map<String, Object>> resultRows = new ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> values)) {
                throw new IllegalStateException("Backend returned an invalid SGPA breakdown row");
            }
            Map<String, Object> mapped = new LinkedHashMap<>();
            values.forEach((key, item) -> {
                if (key instanceof String field) {
                    mapped.put(field, item);
                }
            });
            resultRows.add(mapped);
        }
        return List.copyOf(resultRows);
    }

    static Map<String, Object> simulatorPayload(long schemeVersionId, List<SimulatorSubject> subjects) {
        if (schemeVersionId < 1 || subjects.isEmpty()) {
            throw new IllegalArgumentException("A valid scheme version and at least one subject are required");
        }
        List<Map<String, Object>> values = subjects.stream().map(subject -> {
            if (subject.subjectCode() == null || subject.subjectCode().isBlank()
                    || !Double.isFinite(subject.credits()) || subject.credits() < 0 || subject.credits() > 20
                    || !Double.isFinite(subject.totalMarks()) || subject.totalMarks() < 0 || subject.totalMarks() > 100) {
                throw new IllegalArgumentException("Subject inputs are outside simulator limits");
            }
            return Map.<String, Object>of(
                    "subjectCode", subject.subjectCode().trim(),
                    "credits", subject.credits(),
                    "zeroCredit", subject.credits() == 0,
                    "totalMarks", subject.totalMarks(),
                    "passed", subject.passed());
        }).toList();
        return Map.of("schemeVersionId", schemeVersionId, "subjects", values);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    record SimulatorSubject(String subjectCode, double credits, double totalMarks, boolean passed) {}
}
