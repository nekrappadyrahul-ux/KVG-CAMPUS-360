package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "student-workspace", layout = MainLayout.class)
@PageTitle("Student Workspace | KVG CAMPUS 360")
public class StudentWorkspaceView extends VerticalLayout implements BeforeEnterObserver {

    private static final String STUDENT_READ_OWN = "STUDENT_READ_OWN";
    private static final String PARENT_READ_LINKED = "PARENT_READ_LINKED";
    private static final List<String> VISIBLE_PARENT_FIELDS = List.of(
            "fullName", "usn", "programmeCode", "departmentCode", "currentSemester", "currentSectionCode",
            "studentStatus");

    private final BackendApiClient apiClient;
    private final Grid<Map<String, Object>> linkedStudents = new Grid<>();
    private List<Map<String, Object>> linkedStudentRows = List.of();

    public StudentWorkspaceView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();

        boolean canReadOwn = apiClient.hasAnyPermission(STUDENT_READ_OWN);
        boolean canReadLinked = apiClient.hasAnyPermission(PARENT_READ_LINKED);
        add(new H2(canReadOwn ? "My Student Record" : "Linked Students"));

        if (canReadOwn) {
            loadOwnRecord();
        }
        if (canReadLinked) {
            addLinkedStudents();
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.hasAnyPermission(STUDENT_READ_OWN, PARENT_READ_LINKED)) {
            event.rerouteTo(DashboardView.class);
        }
    }

    private void loadOwnRecord() {
        try {
            Map<String, Object> student = apiClient.myStudentProfile();
            add(new H3(text(student.get("fullName"))));
            FlexLayout details = new FlexLayout();
            details.setFlexWrap(FlexLayout.FlexWrap.WRAP);
            details.getStyle().set("gap", "12px");
            addDetail(details, "Admission number", student.get("admissionNumber"));
            addDetail(details, "USN", student.get("usn"));
            addDetail(details, "Department", student.get("departmentCode"));
            addDetail(details, "Programme", student.get("programmeCode"));
            addDetail(details, "Scheme", student.get("schemeCode"));
            addDetail(details, "Admission year", student.get("admissionYear"));
            addDetail(details, "Current semester", student.get("currentSemester"));
            addDetail(details, "Section", student.get("currentSectionCode"));
            addDetail(details, "Status", student.get("studentStatus"));
            addDetail(details, "Hostel resident", student.get("hostelResident"));
            add(details);
        } catch (RestClientException | IllegalStateException ex) {
            Notification.show("Your student record could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void addLinkedStudents() {
        add(new H3("Verified linked students"));
        TextField search = new TextField("Search linked students");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);

        linkedStudents.addColumn(student -> text(student.get("fullName"))).setHeader("Student").setFlexGrow(1);
        linkedStudents.addColumn(student -> text(student.get("usn"))).setHeader("USN").setAutoWidth(true);
        linkedStudents.addColumn(student -> text(student.get("programmeCode"))).setHeader("Programme").setAutoWidth(true);
        linkedStudents.addColumn(student -> text(student.get("departmentCode"))).setHeader("Department").setAutoWidth(true);
        linkedStudents.addColumn(student -> text(student.get("currentSemester"))).setHeader("Semester").setAutoWidth(true);
        linkedStudents.addColumn(student -> text(student.get("currentSectionCode"))).setHeader("Section").setAutoWidth(true);
        linkedStudents.addColumn(student -> text(student.get("studentStatus"))).setHeader("Status").setAutoWidth(true);
        linkedStudents.setWidthFull();
        search.addValueChangeListener(event -> filterLinkedStudents(event.getValue()));

        Span loadStatus = new Span("Loading linked student records...");
        add(search, loadStatus, linkedStudents);
        try {
            linkedStudentRows = apiClient.linkedStudents().stream()
                    .map(StudentWorkspaceView::parentDisplayRecord)
                    .toList();
            loadStatus.setText(linkedStudentRows.isEmpty()
                    ? "No verified linked student records are available."
                    : linkedStudentRows.size() + " verified linked student(s)");
            filterLinkedStudents(search.getValue());
        } catch (RestClientException | IllegalStateException ex) {
            loadStatus.setText("Linked student records could not be loaded.");
            Notification.show("Linked student records could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void filterLinkedStudents(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        linkedStudents.setItems(linkedStudentRows.stream()
                .filter(row -> normalized.isEmpty() || VISIBLE_PARENT_FIELDS.stream()
                        .map(row::get)
                        .filter(value -> value != null)
                        .anyMatch(value -> value.toString().toLowerCase(Locale.ROOT).contains(normalized)))
                .toList());
    }

    private static void addDetail(FlexLayout details, String label, Object value) {
        if (value == null) {
            return;
        }
        VerticalLayout card = new VerticalLayout(new Span(label), new Span(text(value)));
        card.setPadding(true);
        card.setSpacing(false);
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e1e8f0")
                .set("border-radius", "10px")
                .set("min-width", "150px");
        card.getComponentAt(0).getStyle().set("color", "#5d6e83").set("font-size", "12px");
        card.getComponentAt(1).getStyle().set("color", "#0f2d5c").set("font-weight", "600");
        details.add(card);
    }

    static Map<String, Object> parentDisplayRecord(Map<String, Object> student) {
        Map<String, Object> displayRecord = new LinkedHashMap<>();
        VISIBLE_PARENT_FIELDS.forEach(field -> {
            if (student.containsKey(field)) {
                displayRecord.put(field, student.get(field));
            }
        });
        return displayRecord;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
