package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "notifications", layout = MainLayout.class)
@PageTitle("Notifications | KVG CAMPUS 360")
public class NotificationInboxView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final Grid<Map<String, Object>> notifications = new Grid<>();
    private final Span status = new Span();
    private final Span pageStatus = new Span();
    private List<Map<String, Object>> currentPage = List.of();
    private int page;
    private int totalPages;
    private boolean unreadOnly;
    private String searchText = "";
    private final Button previous = new Button("Previous", event -> loadPage(page - 1));
    private final Button next = new Button("Next", event -> loadPage(page + 1));

    public NotificationInboxView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        add(new H2("Notifications"));

        TextField search = new TextField("Search notifications");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> {
            searchText = event.getValue();
            applyFilter();
        });

        Checkbox unread = new Checkbox("Unread only");
        unread.addValueChangeListener(event -> {
            unreadOnly = event.getValue();
            loadPage(0);
        });

        notifications.addColumn(row -> text(row.get("createdAt"))).setHeader("Received").setAutoWidth(true);
        notifications.addColumn(row -> text(row.get("title"))).setHeader("Title").setAutoWidth(true);
        notifications.addColumn(row -> text(row.get("body"))).setHeader("Message").setFlexGrow(1);
        notifications.addColumn(row -> text(row.get("channel"))).setHeader("Channel").setAutoWidth(true);
        notifications.addComponentColumn(this::readAction).setHeader("Status").setAutoWidth(true);
        notifications.setWidthFull();

        Button refresh = new Button("Refresh", event -> loadPage(page));
        HorizontalLayout filters = new HorizontalLayout(search, unread, refresh);
        filters.setWidthFull();
        filters.setAlignItems(Alignment.END);
        add(filters, status, notifications, new HorizontalLayout(previous, pageStatus, next));
        loadPage(0);
    }

    private void loadPage(int requestedPage) {
        page = requestedPage;
        status.setText("Loading notifications...");
        try {
            Map<String, Object> response = apiClient.myNotifications(page, unreadOnly);
            NotificationPage result = parsePage(response);
            totalPages = result.totalPages();
            if (totalPages > 0 && page >= totalPages) {
                loadPage(totalPages - 1);
                return;
            }
            currentPage = result.notifications();
            status.setText(currentPage.isEmpty() ? "No notifications found."
                    : result.totalElements() + " notification(s)");
            applyFilter();
            updatePager();
        } catch (RestClientException | IllegalStateException ex) {
            currentPage = List.of();
            notifications.setItems(List.of());
            status.setText("Notifications could not be loaded.");
            totalPages = 0;
            updatePager();
            Notification.show("Notifications could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private Component readAction(Map<String, Object> row) {
        if (Boolean.TRUE.equals(row.get("read"))) {
            return new Span("Read");
        }
        return new Button("Mark as read", event -> markAsRead(row));
    }

    private void markAsRead(Map<String, Object> row) {
        Object id = row.get("id");
        if (!(id instanceof Number notificationId)) {
            Notification.show("The notification identifier is invalid.",
                    4000, Notification.Position.TOP_CENTER);
            return;
        }
        try {
            apiClient.markNotificationRead(notificationId.longValue());
            Notification.show("Notification marked as read.", 2500, Notification.Position.TOP_CENTER);
            loadPage(page);
        } catch (RestClientException | IllegalStateException ex) {
            Notification.show("Notification could not be marked as read. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void applyFilter() {
        String query = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        notifications.setItems(currentPage.stream()
                .filter(row -> query.isEmpty()
                        || contains(row.get("title"), query)
                        || contains(row.get("body"), query)
                        || contains(row.get("channel"), query))
                .toList());
    }

    private void updatePager() {
        previous.setEnabled(totalPages > 0 && page > 0);
        next.setEnabled(totalPages > 0 && page + 1 < totalPages);
        pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
    }

    private static boolean contains(Object value, String query) {
        return value != null && value.toString().toLowerCase(Locale.ROOT).contains(query);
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

    static NotificationPage parsePage(Map<String, Object> response) {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IllegalStateException("Backend returned an invalid paginated notification response");
        }
        List<Map<String, Object>> notifications = rows.stream()
                .map(NotificationInboxView::parseRow)
                .toList();
        return new NotificationPage(notifications, pages.intValue(), totalElements.longValue());
    }

    private static Map<String, Object> parseRow(Object row) {
        if (!(row instanceof Map<?, ?> values)) {
            throw new IllegalStateException("Backend returned an invalid notification entry");
        }
        return castRow(values);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    record NotificationPage(List<Map<String, Object>> notifications, int totalPages, long totalElements) {}
}
