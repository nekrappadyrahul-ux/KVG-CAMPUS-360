package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Route(value = "staff", layout = MainLayout.class)
@PageTitle("Staff & HOD Management | KVG CAMPUS 360")
public class StaffManagementView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();
    private Long defaultCollegeId = 1L;

    public StaffManagementView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Staff Directory, Onboarding, Hierarchy & HOD Appointments"));

        if (!apiClient.isAuthenticated()) {
            return;
        }
        try {
            List<Map<String, Object>> colleges = apiClient.listColleges();
            if (!colleges.isEmpty() && colleges.get(0).get("id") instanceof Number n) {
                defaultCollegeId = n.longValue();
            }
        } catch (Exception ignored) {}

        Tab dirTab = new Tab("Staff Directory");
        Tab onboardTab = new Tab("Onboard Staff");
        Tab hodTab = new Tab("HOD Appointments");
        Tab treeTab = new Tab("Org Hierarchy");
        Tabs tabs = new Tabs(dirTab, onboardTab, hodTab, treeTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == dirTab) showDirectory();
            else if (e.getSelectedTab() == onboardTab) showOnboarding();
            else if (e.getSelectedTab() == hodTab) showHodAppointments();
            else showHierarchy();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showDirectory();
    }

    @SuppressWarnings("unchecked")
    private void showDirectory() {
        content.removeAll();
        TextField search = new TextField("Search by name, code, or email");
        search.setWidth("320px");
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("employeeCode")).setHeader("Emp Code").setAutoWidth(true);
        grid.addColumn(m -> m.get("fullName")).setHeader("Full Name").setFlexGrow(1);
        grid.addColumn(m -> m.get("officialEmail")).setHeader("Official Email").setFlexGrow(1);
        grid.addColumn(m -> m.get("staffCategory")).setHeader("Category").setAutoWidth(true);
        grid.addColumn(m -> m.get("employmentStatus")).setHeader("Status").setAutoWidth(true);

        Runnable load = () -> {
            try {
                Map<String, Object> page = apiClient.listStaff(defaultCollegeId, search.getValue(), 0, 50);
                Object rows = page.get("content");
                if (rows instanceof List<?> list) {
                    grid.setItems((List<Map<String, Object>>) list);
                }
            } catch (Exception ex) {
                Notification.show("Load failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };
        Button findBtn = new Button("Search", ev -> load.run());
        content.add(new HorizontalLayout(search, findBtn), grid);
        load.run();
    }

    private void showOnboarding() {
        content.removeAll();
        if (!apiClient.hasAnyPermission("STAFF_MANAGE")) {
            content.add(new Span("STAFF_MANAGE permission required to onboard staff."));
            return;
        }
        TextField fullName = new TextField("Full Name");
        EmailField email = new EmailField("Official Email");
        DatePicker joiningDate = new DatePicker("Joining Date", LocalDate.now());
        ComboBox<String> empType = new ComboBox<>("Employment Type");
        empType.setItems("PERMANENT", "PROBATION", "CONTRACT", "VISITING", "ADHOC");
        empType.setValue("PERMANENT");
        ComboBox<String> category = new ComboBox<>("Staff Category");
        category.setItems("TEACHING", "NON_TEACHING", "TECHNICAL", "LAB_ASSISTANT",
                "ADMINISTRATIVE", "HOSTEL", "LIBRARY", "SPORTS", "MAINTENANCE");
        category.setValue("TEACHING");
        IntegerField deptId = new IntegerField("Department ID (optional)");

        Checkbox createLogin = new Checkbox("Create Login Account", true);
        TextField username = new TextField("Username");
        PasswordField initialPass = new PasswordField("Initial Password (min 12 chars)");
        ComboBox<String> roleCode = new ComboBox<>("Initial Role");
        roleCode.setItems("FACULTY", "REGISTRAR", "DEAN_ACADEMICS", "EXAM_CONTROLLER",
                "ACCOUNTS_OFFICER", "ADMISSION_OFFICER", "HOSTEL_WARDEN", "LIBRARIAN",
                "LAB_INCHARGE", "PLACEMENT_OFFICER", "SPORTS_COORDINATOR", "AUDITOR", "PRINCIPAL");
        roleCode.setValue("FACULTY");

        Button submit = new Button("Onboard Staff", ev -> {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("collegeId", defaultCollegeId);
                body.put("fullName", fullName.getValue().trim());
                body.put("officialEmail", email.getValue().trim());
                body.put("joiningDate", joiningDate.getValue().toString());
                body.put("employmentType", empType.getValue());
                body.put("staffCategory", category.getValue());
                if (deptId.getValue() != null) body.put("departmentId", deptId.getValue().longValue());
                body.put("createLoginAccount", createLogin.getValue());
                if (createLogin.getValue()) {
                    body.put("username", username.getValue().trim());
                    body.put("initialPassword", initialPass.getValue());
                    body.put("initialRoleCode", roleCode.getValue());
                }
                Map<String, Object> created = apiClient.onboardStaff(body);
                Notification.show("Onboarded: " + created.get("employeeCode"), 3500, Notification.Position.TOP_CENTER);
                fullName.clear();
                email.clear();
                username.clear();
                initialPass.clear();
            } catch (Exception ex) {
                Notification.show("Onboarding failed: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        content.add(
                new HorizontalLayout(fullName, email, joiningDate),
                new HorizontalLayout(empType, category, deptId),
                new HorizontalLayout(createLogin, username, initialPass, roleCode),
                submit);
    }

    private void showHodAppointments() {
        content.removeAll();
        IntegerField deptId = new IntegerField("Department ID");
        deptId.setValue(1);
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("employeeName")).setHeader("Employee").setFlexGrow(1);
        grid.addColumn(m -> m.get("status")).setHeader("Status").setAutoWidth(true);
        grid.addColumn(m -> m.get("effectiveFrom")).setHeader("Effective From").setAutoWidth(true);
        grid.addColumn(m -> m.get("active")).setHeader("Active").setAutoWidth(true);

        Runnable load = () -> {
            if (deptId.getValue() == null) return;
            try {
                grid.setItems(apiClient.listHodAppointments(deptId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };

        if (apiClient.hasAnyPermission("HOD_APPOINT_APPROVE")) {
            grid.addComponentColumn(row -> {
                long id = ((Number) row.get("id")).longValue();
                if (!"PENDING".equals(String.valueOf(row.get("status")))) {
                    return new Span("-");
                }
                Button approve = new Button("Approve", ev -> {
                    try {
                        apiClient.approveHodAppointment(id, "Approved via ERP");
                        load.run();
                        Notification.show("HOD appointed.", 3000, Notification.Position.TOP_CENTER);
                    } catch (Exception ex) {
                        Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                    }
                });
                Button reject = new Button("Reject", ev -> {
                    try {
                        apiClient.rejectHodAppointment(id, "Rejected via ERP");
                        load.run();
                    } catch (Exception ex) {
                        Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                    }
                });
                return new HorizontalLayout(approve, reject);
            }).setHeader("Decision");
        }

        IntegerField empId = new IntegerField("Employee ID");
        DatePicker effectiveFrom = new DatePicker("Effective From", LocalDate.now());
        Button proposeBtn = new Button("Propose HOD", ev -> {
            try {
                apiClient.proposeHodAppointment(Map.of(
                        "departmentId", deptId.getValue().longValue(),
                        "employeeId", empId.getValue().longValue(),
                        "effectiveFrom", effectiveFrom.getValue().toString(),
                        "remarks", "Proposed via Web ERP"));
                load.run();
                Notification.show("HOD proposal submitted.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        proposeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button loadBtn = new Button("Load Department History", ev -> load.run());
        content.add(new HorizontalLayout(deptId, loadBtn, empId, effectiveFrom, proposeBtn), grid);
        load.run();
    }

    private void showHierarchy() {
        content.removeAll();
        Pre tree = new Pre();
        try {
            tree.setText(apiClient.getOrgHierarchy(defaultCollegeId).toString());
        } catch (Exception ex) {
            tree.setText("Error loading hierarchy: " + ex.getMessage());
        }
        content.add(tree);
    }
}
