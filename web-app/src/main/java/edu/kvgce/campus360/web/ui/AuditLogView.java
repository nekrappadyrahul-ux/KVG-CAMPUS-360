package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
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

@Route(value = "admin/audit-logs", layout = MainLayout.class)
@PageTitle("Audit Logs | KVG CAMPUS 360")
public class AuditLogView extends VerticalLayout implements BeforeEnterObserver {

    private static final String AUDIT_READ = "AUDIT_READ";
    private static final List<String> VISIBLE_FIELDS = List.of(
            "occurredAt", "actorUsername", "actionType", "entityType", "approvalStatus");

    private final BackendApiClient apiClient;
    private final Grid<Map<String, Object>> auditRows = new Grid<>();
    private final Span status = new Span();
    private final Span pageStatus = new Span();
    private int page;
    private int totalPages;
    private String searchText = "";
    private final Button previous = new Button("Previous", event -> loadPage(page - 1));
    private final Button next = new Button("Next", event -> loadPage(page + 1));
    private List<Map<String, Object>> currentPage = List.of();

    public AuditLogView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        add(new H2("Audit Logs"));

        TextField search = new TextField("Filter current page");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> {
            searchText = event.getValue();
            applyFilter();
        });

        auditRows.addColumn(row -> text(row.get("occurredAt"))).setHeader("Occurred").setAutoWidth(true);
        auditRows.addColumn(row -> text(row.get("actorUsername"))).setHeader("Actor").setAutoWidth(true);
        auditRows.addColumn(row -> text(row.get("actionType"))).setHeader("Action").setAutoWidth(true);
        auditRows.addColumn(row -> text(row.get("entityType"))).setHeader("Record type").setAutoWidth(true);
        auditRows.addColumn(row -> text(row.get("approvalStatus"))).setHeader("Outcome").setAutoWidth(true);
        auditRows.setWidthFull();

        Button refresh = new Button("Refresh", event -> loadPage(page));
        add(new HorizontalLayout(search, refresh), status, auditRows, new HorizontalLayout(previous, pageStatus, next));
        if (apiClient.hasAnyPermission(AUDIT_READ)) {
            loadPage(0);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.hasAnyPermission(AUDIT_READ)) {
            event.rerouteTo(DashboardView.class);
        }
    }

    private void loadPage(int requestedPage) {
        page = requestedPage;
        status.setText("Loading audit records...");
        try {
            AuditPage response = parsePage(apiClient.auditLogs(page));
            totalPages = response.totalPages();
            if (totalPages > 0 && page >= totalPages) {
                loadPage(totalPages - 1);
                return;
            }
            currentPage = response.records();
            status.setText(currentPage.isEmpty() ? "No audit records found."
                    : response.totalElements() + " audit record(s)");
            applyFilter();
            updatePager();
        } catch (RestClientException | IllegalStateException ex) {
            currentPage = List.of();
            auditRows.setItems(List.of());
            totalPages = 0;
            status.setText("Audit records could not be loaded.");
            updatePager();
            Notification.show("Audit records could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void applyFilter() {
        String query = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        auditRows.setItems(currentPage.stream()
                .filter(row -> query.isEmpty() || VISIBLE_FIELDS.stream()
                        .map(row::get)
                        .filter(value -> value != null)
                        .anyMatch(value -> value.toString().toLowerCase(Locale.ROOT).contains(query)))
                .toList());
    }

    private void updatePager() {
        previous.setEnabled(totalPages > 0 && page > 0);
        next.setEnabled(totalPages > 0 && page + 1 < totalPages);
        pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
    }

    static AuditPage parsePage(Map<String, Object> response) {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IllegalStateException("Backend returned an invalid paginated audit response");
        }
        List<Map<String, Object>> records = rows.stream()
                .map(AuditLogView::parseRow)
                .toList();
        return new AuditPage(records, pages.intValue(), totalElements.longValue());
    }

    private static Map<String, Object> parseRow(Object row) {
        if (!(row instanceof Map<?, ?> values)) {
            throw new IllegalStateException("Backend returned an invalid audit entry");
        }
        Map<String, Object> displayRecord = new LinkedHashMap<>();
        VISIBLE_FIELDS.forEach(field -> {
            if (values.containsKey(field)) {
                displayRecord.put(field, values.get(field));
            }
        });
        return displayRecord;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    record AuditPage(List<Map<String, Object>> records, int totalPages, long totalElements) {}
}
