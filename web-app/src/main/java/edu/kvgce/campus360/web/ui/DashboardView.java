package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | KVG CAMPUS 360")
public class DashboardView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final FlexLayout cards = new FlexLayout();
    private final VerticalLayout chartCard = new VerticalLayout();
    private final Span scope = new Span();

    public DashboardView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 heading = new H2(dashboardTitle(apiClient.currentRoles()));
        heading.getStyle().set("margin", "0").set("color", "#0f2d5c");
        scope.getStyle().set("color", "#64748b").set("font-size", "13px");

        Button refresh = new Button("Refresh", VaadinIcon.REFRESH.create(), event -> loadSummary());
        refresh.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        HorizontalLayout header = new HorizontalLayout(new VerticalLayout(heading, scope), refresh);
        header.setWidthFull();
        header.setAlignItems(Alignment.CENTER);
        header.expand(header.getComponentAt(0));

        cards.setWidthFull();
        cards.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        cards.getStyle().set("gap", "16px");

        chartCard.addClassName("kvg-card");
        chartCard.setWidthFull();

        add(header, buildQuickActions(), cards, chartCard);
        loadSummary();
    }

    private FlexLayout buildQuickActions() {
        FlexLayout actions = new FlexLayout();
        actions.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        actions.getStyle().set("gap", "8px");

        if (apiClient.hasAnyPermission("COLLEGE_MANAGE", "DEPARTMENT_MANAGE_ALL", "PLATFORM_MANAGE")) {
            actions.add(quickBtn("Institution & Years", VaadinIcon.BUILDING, InstitutionAdminView.class));
        }
        if (apiClient.hasAnyPermission("STAFF_MANAGE", "HOD_APPOINT_APPROVE")) {
            actions.add(quickBtn("Staff & HODs", VaadinIcon.USERS, StaffManagementView.class));
        }
        if (apiClient.hasAnyPermission("STUDENT_MANAGE", "ADMISSION_OFFICER")) {
            actions.add(quickBtn("Students & Mentors", VaadinIcon.GROUP, StudentManagementView.class));
        }
        if (apiClient.hasAnyPermission("ATTENDANCE_MARK", "MARKS_ENTER_ASSIGNED")) {
            actions.add(quickBtn("Timetable & Marks", VaadinIcon.CALENDAR_CLOCK, AcademicOperationsView.class));
        }
        if (apiClient.hasAnyPermission("EXAM_MANAGE", "FINANCE_MANAGE")) {
            actions.add(quickBtn("Exams & Finance", VaadinIcon.DIPLOMA, ExamFinanceView.class));
        }
        if (apiClient.hasAnyPermission("REPORT_CARD_GENERATE", "WHATSAPP_NOTIFY")) {
            actions.add(quickBtn("Report Cards", VaadinIcon.FILE_TEXT, ReportsView.class));
        }
        if (apiClient.hasAnyPermission("PLATFORM_MANAGE", "BACKUP_MANAGE")) {
            actions.add(quickBtn("System Health", VaadinIcon.SERVER, SystemHealthView.class));
        }
        if (apiClient.hasAnyPermission("AUDIT_READ")) {
            actions.add(quickBtn("Audit Logs", VaadinIcon.CLIPBOARD_CHECK, AuditLogView.class));
        }
        actions.add(quickBtn("Campus Services", VaadinIcon.HOME, CampusOperationsView.class));
        actions.add(quickBtn("VTU Calculator", VaadinIcon.CALC, AcademicsVtuView.class));
        actions.add(quickBtn("Announcements", VaadinIcon.MEGAPHONE, AnnouncementFeedView.class));
        return actions;
    }

    private Button quickBtn(String label, VaadinIcon icon, Class<? extends com.vaadin.flow.component.Component> target) {
        Button b = new Button(label, icon.create(), e -> UI.getCurrent().navigate(target));
        b.addThemeVariants(ButtonVariant.LUMO_SMALL);
        return b;
    }

    private void loadSummary() {
        scope.setText("Loading live metrics...");
        cards.removeAll();
        chartCard.removeAll();
        try {
            Map<String, Object> summary = apiClient.getDashboardSummary();
            scope.setText("Live metrics · " + summary.getOrDefault("scope", "ACCOUNT") + " scope");

            Map<String, Number> numericMetrics = new LinkedHashMap<>();
            summary.forEach((key, value) -> {
                if (!"username".equals(key) && !"roles".equals(key) && !"scope".equals(key)
                        && !"studentId".equals(key)) {
                    cards.add(metricCard(key, value));
                    if (value instanceof Number num) {
                        numericMetrics.put(key, num);
                    }
                }
            });
            if (cards.getComponentCount() == 0) {
                Span empty = new Span("No dashboard metrics are available for this account.");
                empty.getStyle().set("color", "#64748b");
                cards.add(empty);
            }
            renderDistributionChart(numericMetrics);
        } catch (RestClientException | IllegalStateException ex) {
            scope.setText("Dashboard unavailable");
            Notification.show("Dashboard data could not be loaded. Please refresh or contact support.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void renderDistributionChart(Map<String, Number> metrics) {
        H3 chartTitle = new H3("Live Campus Metrics Breakdown");
        chartTitle.getStyle().set("margin", "0 0 8px 0").set("color", "#0f2d5c");
        chartCard.add(chartTitle);

        double max = metrics.values().stream().mapToDouble(Number::doubleValue).filter(v -> v > 0).max().orElse(1.0);
        if (metrics.isEmpty()) {
            chartCard.add(new Span("No numeric metrics available."));
            return;
        }
        metrics.forEach((key, val) -> {
            double pct = Math.min(100.0, Math.max(2.0, (val.doubleValue() / max) * 100.0));
            if (val.doubleValue() == 0.0) {
                pct = 0.0;
            }
            HorizontalLayout rowHeader = new HorizontalLayout(new Span(humanize(key)), new Span(String.valueOf(val)));
            rowHeader.setWidthFull();
            rowHeader.setJustifyContentMode(JustifyContentMode.BETWEEN);
            rowHeader.getStyle().set("font-size", "13px").set("font-weight", "500");

            Div track = new Div();
            track.addClassName("kvg-bar-track");
            Div fill = new Div();
            fill.addClassName("kvg-bar-fill");
            fill.getStyle().set("width", String.format("%.1f%%", pct));
            track.add(fill);

            VerticalLayout row = new VerticalLayout(rowHeader, track);
            row.setPadding(false);
            row.setSpacing(false);
            row.setWidthFull();
            chartCard.add(row);
        });
    }

    private static VerticalLayout metricCard(String key, Object value) {
        VerticalLayout card = new VerticalLayout();
        card.setPadding(false);
        card.setSpacing(false);
        card.addClassName("kvg-metric-card");
        Span label = new Span(humanize(key));
        label.addClassName("kvg-metric-label");
        Span number = new Span(String.valueOf(value));
        number.addClassName("kvg-metric-value");
        card.add(label, number);
        return card;
    }

    private static String dashboardTitle(List<String> roles) {
        Map<String, String> titles = Map.ofEntries(
                Map.entry("SUPER_ADMIN", "Super Admin Dashboard"),
                Map.entry("PRINCIPAL", "Principal Dashboard"),
                Map.entry("REGISTRAR", "Registrar Dashboard"),
                Map.entry("DEAN_ACADEMICS", "Dean Academics Dashboard"),
                Map.entry("HOD", "Department Dashboard"),
                Map.entry("FACULTY", "Faculty Dashboard"),
                Map.entry("MENTOR", "Mentor Dashboard"),
                Map.entry("EXAM_CONTROLLER", "Examination Controller Dashboard"),
                Map.entry("ACCOUNTS_OFFICER", "Accounts & Finance Dashboard"),
                Map.entry("ADMISSION_OFFICER", "Admissions Dashboard"),
                Map.entry("HOSTEL_WARDEN", "Hostel Warden Dashboard"),
                Map.entry("LIBRARIAN", "Library Dashboard"),
                Map.entry("LAB_INCHARGE", "Laboratory Dashboard"),
                Map.entry("PLACEMENT_OFFICER", "Placement Cell Dashboard"),
                Map.entry("SPORTS_COORDINATOR", "Sports & Activities Dashboard"),
                Map.entry("AUDITOR", "Compliance & Audit Dashboard"),
                Map.entry("STUDENT", "Student Dashboard"),
                Map.entry("PARENT", "Parent Dashboard")
        );
        return List.of(
                "SUPER_ADMIN", "PRINCIPAL", "REGISTRAR", "DEAN_ACADEMICS", "HOD",
                "FACULTY", "MENTOR", "EXAM_CONTROLLER", "ACCOUNTS_OFFICER", "ADMISSION_OFFICER",
                "HOSTEL_WARDEN", "LIBRARIAN", "LAB_INCHARGE", "PLACEMENT_OFFICER",
                "SPORTS_COORDINATOR", "AUDITOR", "STUDENT", "PARENT")
                .stream().filter(roles::contains).map(titles::get).findFirst().orElse("My Dashboard");
    }

    private static String humanize(String key) {
        String spaced = key.replaceAll("([a-z])([A-Z])", "$1 $2");
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
