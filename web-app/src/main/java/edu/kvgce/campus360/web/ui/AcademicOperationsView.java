package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Route(value = "academics-ops", layout = MainLayout.class)
@PageTitle("Timetable, Attendance & Assessments | KVG CAMPUS 360")
public class AcademicOperationsView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();

    public AcademicOperationsView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Timetable, Attendance & Assessments"));

        if (!apiClient.isAuthenticated()) {
            return;
        }

        Tab ttTab = new Tab("Section Timetable");
        Tab attTab = new Tab("Attendance Session");
        Tab asmTab = new Tab("Assessments & Locking");
        Tabs tabs = new Tabs(ttTab, attTab, asmTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == ttTab) showTimetable();
            else if (e.getSelectedTab() == attTab) showAttendance();
            else showAssessments();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showTimetable();
    }

    private void showTimetable() {
        content.removeAll();
        IntegerField secId = new IntegerField("Section ID");
        secId.setValue(1);
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("dayOfWeek")).setHeader("Day").setAutoWidth(true);
        grid.addColumn(m -> m.get("startTime") + " - " + m.get("endTime")).setHeader("Time").setAutoWidth(true);
        grid.addColumn(m -> m.get("subjectCode")).setHeader("Subject").setAutoWidth(true);
        grid.addColumn(m -> m.get("facultyName")).setHeader("Faculty").setFlexGrow(1);

        Button load = new Button("Load Timetable", ev -> {
            try {
                grid.setItems(apiClient.getSectionTimetable(secId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        content.add(new HorizontalLayout(secId, load), grid);
    }

    private void showAttendance() {
        content.removeAll();
        IntegerField ayId = new IntegerField("Academic Year ID");
        IntegerField semId = new IntegerField("Semester ID");
        IntegerField secId = new IntegerField("Section ID");
        IntegerField subjId = new IntegerField("Subject ID");
        DatePicker date = new DatePicker("Session Date", LocalDate.now());
        TextField startTime = new TextField("Start (HH:mm)");
        startTime.setValue("09:00");
        TextField endTime = new TextField("End (HH:mm)");
        endTime.setValue("10:00");
        IntegerField stuId = new IntegerField("Student ID");
        ComboBox<String> status = new ComboBox<>("Status");
        status.setItems("PRESENT", "ABSENT", "LATE", "ON_DUTY", "MEDICAL_LEAVE", "APPROVED_LEAVE");
        status.setValue("PRESENT");

        Button markBtn = new Button("Submit Attendance", ev -> {
            try {
                apiClient.markSessionAttendance(Map.of(
                        "academicYearId", ayId.getValue().longValue(),
                        "semesterId", semId.getValue().longValue(),
                        "sectionId", secId.getValue().longValue(),
                        "subjectId", subjId.getValue().longValue(),
                        "sessionDate", date.getValue().toString(),
                        "startTime", startTime.getValue().trim() + ":00",
                        "endTime", endTime.getValue().trim() + ":00",
                        "conductedHours", 1,
                        "entries", List.of(Map.of(
                                "studentId", stuId.getValue().longValue(),
                                "status", status.getValue()))));
                Notification.show("Attendance recorded.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        markBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        content.add(
                new HorizontalLayout(ayId, semId, secId, subjId),
                new HorizontalLayout(date, startTime, endTime, stuId, status),
                markBtn);
    }

    private void showAssessments() {
        content.removeAll();
        IntegerField secId = new IntegerField("Section ID");
        secId.setValue(1);
        IntegerField semId = new IntegerField("Semester ID");
        semId.setValue(1);
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("subjectCode")).setHeader("Subject").setAutoWidth(true);
        grid.addColumn(m -> m.get("assessmentType")).setHeader("Type").setAutoWidth(true);
        grid.addColumn(m -> m.get("title")).setHeader("Title").setFlexGrow(1);
        grid.addColumn(m -> m.get("maxMarks")).setHeader("Max").setAutoWidth(true);
        grid.addColumn(m -> m.get("lockStatus")).setHeader("Lock").setAutoWidth(true);

        Runnable load = () -> {
            try {
                grid.setItems(apiClient.listAssessments(secId.getValue().longValue(), semId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };

        if (apiClient.hasAnyPermission("MARKS_APPROVE_DEPARTMENT", "RESULTS_PUBLISH")) {
            grid.addComponentColumn(row -> {
                long id = ((Number) row.get("id")).longValue();
                boolean open = "OPEN".equals(String.valueOf(row.get("lockStatus")));
                return new Button(open ? "Lock" : "Reopen", ev -> {
                    try {
                        if (open) apiClient.lockAssessment(id);
                        else apiClient.reopenAssessment(id, "Reopened via ERP");
                        load.run();
                        Notification.show("Assessment updated.", 2500, Notification.Position.TOP_CENTER);
                    } catch (Exception ex) {
                        Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                    }
                });
            }).setHeader("Action");
        }

        IntegerField ayId = new IntegerField("AY ID");
        IntegerField subjId = new IntegerField("Subject ID");
        ComboBox<String> type = new ComboBox<>("Type");
        type.setItems("IA_1", "IA_2", "IA_3", "ASSIGNMENT", "LAB", "PROJECT", "SEE");
        type.setValue("IA_1");
        TextField title = new TextField("Title");
        NumberField maxMarks = new NumberField("Max Marks");
        maxMarks.setValue(25d);

        Button createBtn = new Button("Create Assessment", ev -> {
            try {
                apiClient.createAssessment(Map.of(
                        "academicYearId", ayId.getValue().longValue(),
                        "semesterId", semId.getValue().longValue(),
                        "sectionId", secId.getValue().longValue(),
                        "subjectId", subjId.getValue().longValue(),
                        "assessmentType", type.getValue(),
                        "title", title.getValue().trim(),
                        "maxMarks", maxMarks.getValue()));
                load.run();
                Notification.show("Assessment created.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button loadBtn = new Button("Load Assessments", ev -> load.run());
        content.add(
                new HorizontalLayout(secId, semId, loadBtn),
                new HorizontalLayout(ayId, subjId, type, title, maxMarks, createBtn),
                grid);
    }
}
