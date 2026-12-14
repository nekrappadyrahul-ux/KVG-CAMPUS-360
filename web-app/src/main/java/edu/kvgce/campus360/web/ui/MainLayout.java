package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.client.RestClientException;

public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final BackendApiClient apiClient;

    public MainLayout(BackendApiClient apiClient) {
        this.apiClient = apiClient;

        H2 logo = new H2("KVG CAMPUS 360");
        logo.getStyle().set("font-size", "18px").set("margin", "0").set("color", "#0f2d5c");

        Span userBadge = new Span(apiClient.currentUsername() != null
                ? apiClient.currentUsername() + " · " + String.join(", ", apiClient.currentRoles())
                : "");
        userBadge.getStyle().set("color", "#4a607a").set("font-size", "13px");

        Button logoutBtn = new Button("Logout", e -> {
            try {
                apiClient.logout();
                UI.getCurrent().navigate("login");
            } catch (RestClientException | IllegalStateException ex) {
                Notification.show(
                        "Logout could not be confirmed by the server. Your local session was cleared.",
                        4000, Notification.Position.TOP_CENTER);
                UI.getCurrent().navigate("login");
            }
        });

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logo, userBadge, logoutBtn);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(logo);
        header.setWidthFull();
        header.getStyle().set("padding", "8px 16px");
        addToNavbar(header);

        List<Component> links = new ArrayList<>();
        links.add(new RouterLink("Dashboard", DashboardView.class));
        links.add(new RouterLink("VTU SGPA Calculator", AcademicsVtuView.class));
        links.add(new RouterLink("Global Directory & Search", DirectoryView.class));
        links.add(new RouterLink("Campus Hub & Requests", CampusHubView.class));
        links.add(new RouterLink("Announcements", AnnouncementFeedView.class));
        links.add(new RouterLink("Notifications", NotificationInboxView.class));
        if (apiClient.hasAnyPermission("COLLEGE_MANAGE", "DEPARTMENT_MANAGE_ALL", "DEPARTMENT_MANAGE_OWN", "PLATFORM_MANAGE")) {
            links.add(new RouterLink("Institution & Academics", InstitutionAdminView.class));
        }
        if (apiClient.hasAnyPermission("STAFF_MANAGE", "STAFF_READ_DEPARTMENT", "HOD_APPOINT_APPROVE", "COLLEGE_MANAGE")) {
            links.add(new RouterLink("Staff & HODs", StaffManagementView.class));
        }
        if (apiClient.hasAnyPermission("STUDENT_MANAGE", "ADMISSION_OFFICER", "DEPARTMENT_MANAGE_ALL", "DEPARTMENT_MANAGE_OWN", "COLLEGE_MANAGE")) {
            links.add(new RouterLink("Students & Mentors", StudentManagementView.class));
        }
        if (apiClient.hasAnyPermission("ATTENDANCE_MARK", "ATTENDANCE_CORRECT_APPROVE", "MARKS_ENTER_ASSIGNED", "MARKS_APPROVE_DEPARTMENT", "RESULTS_PUBLISH")) {
            links.add(new RouterLink("Timetable, Attendance & Marks", AcademicOperationsView.class));
        }
        if (apiClient.hasAnyPermission("EXAM_MANAGE", "FINANCE_MANAGE", "RESULTS_PUBLISH")) {
            links.add(new RouterLink("Examinations & Finance", ExamFinanceView.class));
        }
        links.add(new RouterLink("Hostels, Library, Labs & Placements", CampusOperationsView.class));
        if (apiClient.hasAnyPermission("STUDENT_READ_OWN", "PARENT_READ_LINKED")) {
            links.add(new RouterLink(apiClient.hasAnyPermission("STUDENT_READ_OWN")
                    ? "My Student Record" : "Linked Students", StudentWorkspaceView.class));
        }
        if (apiClient.hasAnyPermission("STUDENT_READ_MENTEES")) {
            links.add(new RouterLink("Mentor Dashboard", MentorWorkspaceView.class));
        }
        if (apiClient.hasAnyPermission("REPORT_CARD_GENERATE", "MARKS_APPROVE_DEPARTMENT", "RESULTS_PUBLISH", "WHATSAPP_NOTIFY")) {
            links.add(new RouterLink("Report Cards & WhatsApp", ReportsView.class));
        }
        if (apiClient.hasAnyPermission("PLATFORM_MANAGE", "BACKUP_MANAGE", "AUDIT_READ")) {
            links.add(new RouterLink("System Health", SystemHealthView.class));
        }
        if (apiClient.hasAnyPermission("AUDIT_READ")) {
            links.add(new RouterLink("Audit Logs", AuditLogView.class));
        }
        links.add(new RouterLink("Change Password", ChangePasswordView.class));
        VerticalLayout nav = new VerticalLayout();
        nav.add(links.toArray(Component[]::new));
        nav.setPadding(true);
        addToDrawer(nav);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.isAuthenticated()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        if (apiClient.isMustChangePassword() && event.getNavigationTarget() != ChangePasswordView.class) {
            event.rerouteTo(ChangePasswordView.class);
        }
    }
}
