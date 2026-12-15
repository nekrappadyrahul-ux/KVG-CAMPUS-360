package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import edu.kvgce.campus360.web.client.BackendApiClient;
import org.springframework.web.client.RestClientException;

public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final BackendApiClient apiClient;

    public MainLayout(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPrimarySection(Section.DRAWER);

        H2 logo = new H2("KVG CAMPUS 360");
        logo.getStyle().set("font-size", "18px").set("margin", "0").set("color", "#ffffff").set("font-weight", "700");

        String roleText = apiClient.currentRoles().isEmpty() ? "USER" : String.join(", ", apiClient.currentRoles());
        Span userBadge = new Span((apiClient.currentUsername() != null ? apiClient.currentUsername() : "Account")
                + " · " + roleText);
        userBadge.addClassName("kvg-user-pill");

        Button notifBtn = new Button(VaadinIcon.BELL.create(), e -> UI.getCurrent().navigate(NotificationInboxView.class));
        notifBtn.addClassName("kvg-topbar-btn");
        notifBtn.getElement().setAttribute("title", "Notifications");

        Button logoutBtn = new Button("Logout", VaadinIcon.SIGN_OUT.create(), e -> {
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
        logoutBtn.addClassName("kvg-topbar-btn");

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logo, notifBtn, userBadge, logoutBtn);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(logo);
        header.setWidthFull();
        header.getStyle().set("padding", "6px 16px");
        addToNavbar(header);

        Div drawerHeader = new Div();
        drawerHeader.addClassName("kvg-drawer-header");
        Span brand = new Span("KVGCE Sullia · VTU ERP");
        brand.addClassName("kvg-drawer-brand");
        Span sub = new Span("Enterprise Academic Platform");
        sub.addClassName("kvg-drawer-sub");
        VerticalLayout brandStack = new VerticalLayout(brand, sub);
        brandStack.setPadding(false);
        brandStack.setSpacing(false);
        drawerHeader.add(brandStack);

        SideNav nav = buildNavigation();
        nav.addClassName("kvg-sidenav");

        Scroller scroller = new Scroller(nav);
        scroller.setSizeFull();
        addToDrawer(drawerHeader, scroller);
    }

    private SideNav buildNavigation() {
        SideNav nav = new SideNav();

        SideNavItem overviewGroup = new SideNavItem("Overview");
        overviewGroup.setExpanded(true);
        overviewGroup.addItem(new SideNavItem("Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create()));
        overviewGroup.addItem(new SideNavItem("Global Directory", DirectoryView.class, VaadinIcon.SEARCH.create()));
        if (apiClient.hasAnyPermission("STUDENT_READ_OWN", "PARENT_READ_LINKED")) {
            overviewGroup.addItem(new SideNavItem(
                    apiClient.hasAnyPermission("STUDENT_READ_OWN") ? "My Student Record" : "Linked Students",
                    StudentWorkspaceView.class, VaadinIcon.ACADEMY_CAP.create()));
        }
        if (apiClient.hasAnyPermission("STUDENT_READ_MENTEES")) {
            overviewGroup.addItem(new SideNavItem("Mentor Dashboard", MentorWorkspaceView.class, VaadinIcon.USER_HEART.create()));
        }
        nav.addItem(overviewGroup);

        SideNavItem adminGroup = new SideNavItem("Administration");
        adminGroup.setExpanded(true);
        if (apiClient.hasAnyPermission("COLLEGE_MANAGE", "DEPARTMENT_MANAGE_ALL", "DEPARTMENT_MANAGE_OWN", "PLATFORM_MANAGE")) {
            adminGroup.addItem(new SideNavItem("Institution & Years", InstitutionAdminView.class, VaadinIcon.BUILDING.create()));
        }
        if (apiClient.hasAnyPermission("STAFF_MANAGE", "STAFF_READ_DEPARTMENT", "HOD_APPOINT_APPROVE", "COLLEGE_MANAGE")) {
            adminGroup.addItem(new SideNavItem("Staff & HODs", StaffManagementView.class, VaadinIcon.USERS.create()));
        }
        if (apiClient.hasAnyPermission("STUDENT_MANAGE", "ADMISSION_OFFICER", "DEPARTMENT_MANAGE_ALL", "DEPARTMENT_MANAGE_OWN", "COLLEGE_MANAGE")) {
            adminGroup.addItem(new SideNavItem("Students & Mentors", StudentManagementView.class, VaadinIcon.GROUP.create()));
        }
        if (apiClient.hasAnyPermission("PLATFORM_MANAGE", "BACKUP_MANAGE", "AUDIT_READ")) {
            adminGroup.addItem(new SideNavItem("System Health", SystemHealthView.class, VaadinIcon.SERVER.create()));
        }
        if (apiClient.hasAnyPermission("AUDIT_READ")) {
            adminGroup.addItem(new SideNavItem("Audit Logs", AuditLogView.class, VaadinIcon.CLIPBOARD_CHECK.create()));
        }
        if (!adminGroup.getItems().isEmpty()) {
            nav.addItem(adminGroup);
        }

        SideNavItem academicGroup = new SideNavItem("Academics & VTU");
        academicGroup.setExpanded(true);
        academicGroup.addItem(new SideNavItem("VTU SGPA Calculator", AcademicsVtuView.class, VaadinIcon.CALC.create()));
        if (apiClient.hasAnyPermission("ATTENDANCE_MARK", "ATTENDANCE_CORRECT_APPROVE", "MARKS_ENTER_ASSIGNED", "MARKS_APPROVE_DEPARTMENT", "RESULTS_PUBLISH")) {
            academicGroup.addItem(new SideNavItem("Timetable & Marks", AcademicOperationsView.class, VaadinIcon.CALENDAR_CLOCK.create()));
        }
        if (apiClient.hasAnyPermission("EXAM_MANAGE", "FINANCE_MANAGE", "RESULTS_PUBLISH")) {
            academicGroup.addItem(new SideNavItem("Exams & Finance", ExamFinanceView.class, VaadinIcon.DIPLOMA.create()));
        }
        nav.addItem(academicGroup);

        SideNavItem campusGroup = new SideNavItem("Campus & Communication");
        campusGroup.setExpanded(true);
        campusGroup.addItem(new SideNavItem("Campus Services", CampusOperationsView.class, VaadinIcon.HOME.create()));
        campusGroup.addItem(new SideNavItem("Requests & Grievances", CampusHubView.class, VaadinIcon.COMMENTS.create()));
        campusGroup.addItem(new SideNavItem("Announcements", AnnouncementFeedView.class, VaadinIcon.MEGAPHONE.create()));
        campusGroup.addItem(new SideNavItem("Notifications", NotificationInboxView.class, VaadinIcon.BELL.create()));
        if (apiClient.hasAnyPermission("REPORT_CARD_GENERATE", "MARKS_APPROVE_DEPARTMENT", "RESULTS_PUBLISH", "WHATSAPP_NOTIFY")) {
            campusGroup.addItem(new SideNavItem("Report Cards & WhatsApp", ReportsView.class, VaadinIcon.FILE_TEXT.create()));
        }
        nav.addItem(campusGroup);

        SideNavItem accountGroup = new SideNavItem("Account");
        accountGroup.addItem(new SideNavItem("Change Password", ChangePasswordView.class, VaadinIcon.KEY.create()));
        nav.addItem(accountGroup);

        return nav;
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
