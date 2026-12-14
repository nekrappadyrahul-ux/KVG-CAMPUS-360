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

@Route(value = "students", layout = MainLayout.class)
@PageTitle("Students, Guardians & Mentors | KVG CAMPUS 360")
public class StudentManagementView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();
    private Long defaultCollegeId = 1L;

    public StudentManagementView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Student Directory, Registration, Guardians & Mentors"));

        if (!apiClient.isAuthenticated()) {
            return;
        }
        try {
            List<Map<String, Object>> colleges = apiClient.listColleges();
            if (!colleges.isEmpty() && colleges.get(0).get("id") instanceof Number n) {
                defaultCollegeId = n.longValue();
            }
        } catch (Exception ignored) {}

        Tab dirTab = new Tab("Student Directory");
        Tab regTab = new Tab("Register Student");
        Tab guardTab = new Tab("Link Guardian & Mentor");
        Tabs tabs = new Tabs(dirTab, regTab, guardTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == dirTab) showDirectory();
            else if (e.getSelectedTab() == regTab) showRegistration();
            else showGuardianMentor();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showDirectory();
    }

    @SuppressWarnings("unchecked")
    private void showDirectory() {
        content.removeAll();
        TextField query = new TextField("Search USN or Name");
        query.setWidth("300px");
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("admissionNumber")).setHeader("Adm No").setAutoWidth(true);
        grid.addColumn(m -> m.get("usn")).setHeader("USN").setAutoWidth(true);
        grid.addColumn(m -> m.get("fullName")).setHeader("Full Name").setFlexGrow(1);
        grid.addColumn(m -> m.get("currentSemester")).setHeader("Sem").setAutoWidth(true);
        grid.addColumn(m -> m.get("status")).setHeader("Status").setAutoWidth(true);

        Runnable load = () -> {
            try {
                Map<String, Object> page = apiClient.listStudents(defaultCollegeId, query.getValue(), 0, 50);
                if (page.get("content") instanceof List<?> list) {
                    grid.setItems((List<Map<String, Object>>) list);
                }
            } catch (Exception ex) {
                Notification.show("Load failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };
        Button findBtn = new Button("Search", ev -> load.run());
        content.add(new HorizontalLayout(query, findBtn), grid);
        load.run();
    }

    private void showRegistration() {
        content.removeAll();
        if (!apiClient.hasAnyPermission("STUDENT_MANAGE")) {
            content.add(new Span("STUDENT_MANAGE permission required to register students."));
            return;
        }
        IntegerField deptId = new IntegerField("Department ID");
        IntegerField progId = new IntegerField("Programme ID");
        IntegerField schemeId = new IntegerField("Scheme ID");
        schemeId.setValue(6);
        TextField admNo = new TextField("Admission Number");
        TextField usn = new TextField("USN (optional)");
        TextField fullName = new TextField("Full Name");
        EmailField email = new EmailField("Official Email");
        IntegerField admYear = new IntegerField("Admission Year");
        admYear.setValue(LocalDate.now().getYear());
        IntegerField sem = new IntegerField("Current Semester");
        sem.setValue(1);
        ComboBox<String> entryType = new ComboBox<>("Entry Type");
        entryType.setItems("REGULAR", "LATERAL", "TRANSFER", "READMISSION");
        entryType.setValue("REGULAR");

        Checkbox createLogin = new Checkbox("Create Student Login", true);
        TextField username = new TextField("Username");
        PasswordField initialPass = new PasswordField("Initial Password (min 12 chars)");

        Button regBtn = new Button("Register Student", ev -> {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("collegeId", defaultCollegeId);
                body.put("departmentId", deptId.getValue().longValue());
                body.put("programmeId", progId.getValue().longValue());
                body.put("schemeId", schemeId.getValue().longValue());
                body.put("admissionNumber", admNo.getValue().trim());
                if (!usn.isEmpty()) body.put("usn", usn.getValue().trim());
                body.put("fullName", fullName.getValue().trim());
                if (!email.isEmpty()) body.put("officialEmail", email.getValue().trim());
                body.put("admissionYear", admYear.getValue());
                body.put("entryType", entryType.getValue());
                body.put("currentSemester", sem.getValue());
                body.put("hostelResident", false);
                body.put("createLoginAccount", createLogin.getValue());
                if (createLogin.getValue()) {
                    body.put("username", username.getValue().trim());
                    body.put("initialPassword", initialPass.getValue());
                }
                Map<String, Object> created = apiClient.registerStudent(body);
                Notification.show("Registered student ID: " + created.get("id"), 3500, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Registration failed: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        regBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        content.add(
                new HorizontalLayout(deptId, progId, schemeId, entryType),
                new HorizontalLayout(admNo, usn, fullName, email),
                new HorizontalLayout(admYear, sem, createLogin, username, initialPass),
                regBtn);
    }

    private void showGuardianMentor() {
        content.removeAll();
        IntegerField studentId = new IntegerField("Student ID");
        TextField gName = new TextField("Guardian Full Name");
        TextField gPhone = new TextField("Phone");
        ComboBox<String> rel = new ComboBox<>("Relationship");
        rel.setItems("FATHER", "MOTHER", "GUARDIAN", "OTHER");
        rel.setValue("FATHER");
        Checkbox createParent = new Checkbox("Create Parent Login", true);
        TextField pUser = new TextField("Parent Username");
        PasswordField pPass = new PasswordField("Parent Password (min 12)");
        Button linkBtn = new Button("Link Guardian", ev -> {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("fullName", gName.getValue().trim());
                body.put("phone", gPhone.getValue().trim());
                body.put("relationship", rel.getValue());
                body.put("primary", true);
                body.put("canViewAcademics", true);
                body.put("canViewFees", true);
                body.put("canReceiveReports", true);
                body.put("communicationConsent", true);
                body.put("verified", true);
                body.put("createParentAccount", createParent.getValue());
                if (createParent.getValue()) {
                    body.put("username", pUser.getValue().trim());
                    body.put("initialPassword", pPass.getValue());
                }
                apiClient.linkGuardian(studentId.getValue().longValue(), body);
                Notification.show("Guardian linked.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        linkBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        IntegerField mStudentId = new IntegerField("Student ID");
        IntegerField mentorEmpId = new IntegerField("Mentor Employee ID");
        IntegerField ayId = new IntegerField("Academic Year ID");
        DatePicker effFrom = new DatePicker("Effective From", LocalDate.now());
        Button assignMentorBtn = new Button("Assign Primary Mentor", ev -> {
            try {
                apiClient.assignMentor(Map.of(
                        "studentId", mStudentId.getValue().longValue(),
                        "mentorEmployeeId", mentorEmpId.getValue().longValue(),
                        "academicYearId", ayId.getValue().longValue(),
                        "assignmentType", "PRIMARY",
                        "effectiveFrom", effFrom.getValue().toString()));
                Notification.show("Mentor assigned.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });

        content.add(
                new HorizontalLayout(studentId, gName, gPhone, rel),
                new HorizontalLayout(createParent, pUser, pPass, linkBtn),
                new HorizontalLayout(mStudentId, mentorEmpId, ayId, effFrom, assignMentorBtn));
    }
}
