package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "admin/system-health", layout = MainLayout.class)
@PageTitle("System Health | KVG CAMPUS 360")
public class SystemHealthView extends VerticalLayout implements BeforeEnterObserver {

    private static final String[] HEALTH_PERMISSIONS = {"PLATFORM_MANAGE", "BACKUP_MANAGE", "AUDIT_READ"};

    private final BackendApiClient apiClient;
    private final Span databaseStatus = new Span();
    private final Grid<Map<String, Object>> migrations = new Grid<>();

    public SystemHealthView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        add(new H2("System Health"));

        databaseStatus.getStyle()
                .set("padding", "12px 16px")
                .set("border-radius", "8px")
                .set("font-weight", "600");

        migrations.addColumn(row -> display(row.get("version"))).setHeader("Version").setAutoWidth(true);
        migrations.addColumn(row -> display(row.get("description"))).setHeader("Migration").setFlexGrow(1);
        migrations.addColumn(row -> display(row.get("installed_on"))).setHeader("Installed").setAutoWidth(true);
        migrations.addColumn(row -> display(row.get("success"))).setHeader("Successful").setAutoWidth(true);
        migrations.setWidthFull();

        Button refresh = new Button("Refresh", event -> loadHealth());
        add(databaseStatus, new H3("Recent database migrations"), migrations, refresh);
        if (apiClient.hasAnyPermission(HEALTH_PERMISSIONS)) {
            loadHealth();
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.hasAnyPermission(HEALTH_PERMISSIONS)) {
            event.rerouteTo(DashboardView.class);
        }
    }

    private void loadHealth() {
        try {
            Map<String, Object> health = apiClient.getSystemHealth();
            String status = display(health.get("databaseStatus"));
            databaseStatus.setText("Database: " + status);
            databaseStatus.getStyle()
                    .set("background", "UP".equals(status) ? "#e7f6ec" : "#fde8e8")
                    .set("color", "UP".equals(status) ? "#176b37" : "#a32020");
            Object result = health.get("recentMigrations");
            if (result instanceof List<?> rows) {
                migrations.setItems(rows.stream()
                        .filter(Map.class::isInstance)
                        .map(row -> castRow((Map<?, ?>) row))
                        .toList());
            } else {
                migrations.setItems(List.of());
            }
        } catch (RestClientException | IllegalStateException ex) {
            databaseStatus.setText("System health could not be loaded");
            databaseStatus.getStyle().set("background", "#fde8e8").set("color", "#a32020");
            migrations.setItems(List.of());
            Notification.show("System health could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private static Map<String, Object> castRow(Map<?, ?> row) {
        java.util.LinkedHashMap<String, Object> values = new java.util.LinkedHashMap<>();
        row.forEach((key, value) -> {
            if (key instanceof String field) {
                values.put(field, value);
            }
        });
        return values;
    }

    private static String display(Object value) {
        return value == null ? "" : value.toString();
    }
}
