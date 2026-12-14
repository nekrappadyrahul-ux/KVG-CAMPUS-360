package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Route(value = "institution", layout = MainLayout.class)
@PageTitle("Institution & Academics Setup | KVG CAMPUS 360")
public class InstitutionAdminView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();
    private Long defaultCollegeId = 1L;

    public InstitutionAdminView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Institution, Departments, Programmes & Academic Calendar"));

        if (!apiClient.isAuthenticated()) {
            return;
        }
        try {
            List<Map<String, Object>> colleges = apiClient.listColleges();
            if (!colleges.isEmpty() && colleges.get(0).get("id") instanceof Number n) {
                defaultCollegeId = n.longValue();
            }
        } catch (Exception ex) {
            add(new Span("Unable to load college profile: " + ex.getMessage()));
        }

        Tab deptTab = new Tab("Departments");
        Tab progTab = new Tab("Programmes");
        Tab ayTab = new Tab("Academic Years & Semesters");
        Tabs tabs = new Tabs(deptTab, progTab, ayTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == deptTab) showDepartments();
            else if (e.getSelectedTab() == progTab) showProgrammes();
            else showAcademicYears();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showDepartments();
    }

    private void showDepartments() {
        content.removeAll();
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("code")).setHeader("Code").setAutoWidth(true);
        grid.addColumn(m -> m.get("name")).setHeader("Department Name").setFlexGrow(1);
        grid.addColumn(m -> m.get("departmentType")).setHeader("Type").setAutoWidth(true);
        grid.addColumn(m -> m.get("active")).setHeader("Active").setAutoWidth(true);

        boolean canManage = apiClient.hasAnyPermission("DEPARTMENT_MANAGE_ALL", "COLLEGE_MANAGE", "PLATFORM_MANAGE");
        if (canManage) {
            grid.addComponentColumn(row -> {
                long id = ((Number) row.get("id")).longValue();
                boolean active = Boolean.TRUE.equals(row.get("active"));
                Button btn = new Button(active ? "Archive" : "Restore", ev -> {
                    try {
                        if (active) apiClient.archiveDepartment(id);
                        else apiClient.restoreDepartment(id);
                        grid.setItems(apiClient.listDepartments(defaultCollegeId, false));
                        Notification.show("Department updated.", 2500, Notification.Position.TOP_CENTER);
                    } catch (Exception ex) {
                        Notification.show("Action failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                    }
                });
                return btn;
            }).setHeader("Action");

            TextField code = new TextField("Code");
            TextField name = new TextField("Department Name");
            ComboBox<String> type = new ComboBox<>("Type");
            type.setItems("ENGINEERING", "SCIENCE", "MANAGEMENT", "RESEARCH", "GENERAL");
            type.setValue("ENGINEERING");
            Button addBtn = new Button("Add Department", ev -> {
                try {
                    apiClient.createDepartment(Map.of(
                            "collegeId", defaultCollegeId,
                            "code", code.getValue().trim(),
                            "name", name.getValue().trim(),
                            "departmentType", type.getValue()));
                    code.clear();
                    name.clear();
                    grid.setItems(apiClient.listDepartments(defaultCollegeId, false));
                    Notification.show("Department created.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            content.add(new HorizontalLayout(code, name, type, addBtn));
        }

        try {
            grid.setItems(apiClient.listDepartments(defaultCollegeId, false));
        } catch (Exception ex) {
            content.add(new Span("Load error: " + ex.getMessage()));
        }
        content.add(grid);
    }

    private void showProgrammes() {
        content.removeAll();
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("code")).setHeader("Code").setAutoWidth(true);
        grid.addColumn(m -> m.get("name")).setHeader("Programme").setFlexGrow(1);
        grid.addColumn(m -> m.get("level")).setHeader("Level").setAutoWidth(true);
        grid.addColumn(m -> m.get("totalSemesters")).setHeader("Semesters").setAutoWidth(true);
        grid.addColumn(m -> m.get("active")).setHeader("Active").setAutoWidth(true);

        if (apiClient.hasAnyPermission("DEPARTMENT_MANAGE_ALL", "COLLEGE_MANAGE")) {
            IntegerField deptId = new IntegerField("Dept ID");
            TextField code = new TextField("Code");
            TextField name = new TextField("Programme Name");
            ComboBox<String> level = new ComboBox<>("Level");
            level.setItems("UG", "PG", "MBA", "PHD", "DIPLOMA");
            level.setValue("UG");
            IntegerField years = new IntegerField("Years");
            years.setValue(4);
            IntegerField sems = new IntegerField("Semesters");
            sems.setValue(8);
            Button addBtn = new Button("Add Programme", ev -> {
                try {
                    apiClient.createProgramme(Map.of(
                            "collegeId", defaultCollegeId,
                            "departmentId", deptId.getValue().longValue(),
                            "code", code.getValue().trim(),
                            "name", name.getValue().trim(),
                            "level", level.getValue(),
                            "durationYears", years.getValue(),
                            "totalSemesters", sems.getValue()));
                    grid.setItems(apiClient.listProgrammes(defaultCollegeId, false));
                    Notification.show("Programme created.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            content.add(new HorizontalLayout(deptId, code, name, level, years, sems, addBtn));
        }

        try {
            grid.setItems(apiClient.listProgrammes(defaultCollegeId, false));
        } catch (Exception ex) {
            content.add(new Span("Load error: " + ex.getMessage()));
        }
        content.add(grid);
    }

    private void showAcademicYears() {
        content.removeAll();
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("yearLabel")).setHeader("Academic Year").setAutoWidth(true);
        grid.addColumn(m -> m.get("startDate")).setHeader("Start").setAutoWidth(true);
        grid.addColumn(m -> m.get("endDate")).setHeader("End").setAutoWidth(true);
        grid.addColumn(m -> m.get("current")).setHeader("Current").setAutoWidth(true);

        if (apiClient.hasAnyPermission("COLLEGE_MANAGE", "PLATFORM_MANAGE")) {
            grid.addComponentColumn(row -> new Button("Set Current", ev -> {
                try {
                    apiClient.setCurrentAcademicYear(((Number) row.get("id")).longValue());
                    grid.setItems(apiClient.listAcademicYears(defaultCollegeId));
                    Notification.show("Current academic year updated.", 2500, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            })).setHeader("Action");

            TextField label = new TextField("Year Label (e.g. 2026-27)");
            DatePicker start = new DatePicker("Start Date", LocalDate.of(2026, 8, 1));
            DatePicker end = new DatePicker("End Date", LocalDate.of(2027, 6, 30));
            Checkbox isCur = new Checkbox("Set Current", true);
            Button addBtn = new Button("Add Year", ev -> {
                try {
                    apiClient.createAcademicYear(Map.of(
                            "collegeId", defaultCollegeId,
                            "yearLabel", label.getValue().trim(),
                            "startDate", start.getValue().toString(),
                            "endDate", end.getValue().toString(),
                            "current", isCur.getValue()));
                    grid.setItems(apiClient.listAcademicYears(defaultCollegeId));
                    Notification.show("Academic year created.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            content.add(new HorizontalLayout(label, start, end, isCur, addBtn));
        }

        try {
            grid.setItems(apiClient.listAcademicYears(defaultCollegeId));
        } catch (Exception ex) {
            content.add(new Span("Load error: " + ex.getMessage()));
        }
        content.add(grid);
    }
}
