package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "announcements", layout = MainLayout.class)
@PageTitle("Announcements | KVG CAMPUS 360")
public class AnnouncementFeedView extends VerticalLayout {

    private static final int PAGE_SIZE = 20;
    private static final List<String> DISPLAY_FIELDS = List.of(
            "id", "title", "message", "category", "priority", "pinned",
            "acknowledgementRequired", "publishAt", "readAt", "acknowledgedAt");

    private final BackendApiClient apiClient;
    private final Grid<Map<String, Object>> announcements = new Grid<>();
    private final Span status = new Span();
    private final Span pageStatus = new Span();
    private List<Map<String, Object>> currentPage = List.of();
    private int page;
    private int totalPages;
    private String searchText = "";
    private final Button previous = new Button("Previous", event -> loadPage(page - 1));
    private final Button next = new Button("Next", event -> loadPage(page + 1));

    public AnnouncementFeedView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        add(new H2("Announcements"));

        TextField search = new TextField("Search announcements");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> {
            searchText = event.getValue();
            applyFilter();
        });

        announcements.addColumn(row -> text(row.get("publishAt"))).setHeader("Published").setAutoWidth(true);
        announcements.addColumn(row -> text(row.get("title"))).setHeader("Title").setAutoWidth(true);
        announcements.addColumn(row -> text(row.get("category"))).setHeader("Category").setAutoWidth(true);
        announcements.addColumn(row -> text(row.get("priority"))).setHeader("Priority").setAutoWidth(true);
        announcements.addColumn(row -> text(row.get("message"))).setHeader("Message").setFlexGrow(1);
        announcements.addColumn(row -> Boolean.TRUE.equals(row.get("pinned")) ? "Pinned" : "")
                .setHeader("Pinned").setAutoWidth(true);
        announcements.addComponentColumn(this::readAction).setHeader("Status").setAutoWidth(true);
        announcements.setWidthFull();

        Button refresh = new Button("Refresh", event -> loadPage(page));
        HorizontalLayout filters = new HorizontalLayout(search, refresh);
        filters.setWidthFull();
        filters.setAlignItems(Alignment.END);
        add(filters, status, announcements, new HorizontalLayout(previous, pageStatus, next));
        loadPage(0);
    }

    private void loadPage(int requestedPage) {
        page = requestedPage;
        status.setText("Loading announcements...");
        try {
            AnnouncementPage result = parsePage(apiClient.myAnnouncements(page, PAGE_SIZE));
            totalPages = result.totalPages();
            if (totalPages > 0 && page >= totalPages) {
                loadPage(totalPages - 1);
                return;
            }
            currentPage = result.announcements();
            status.setText(currentPage.isEmpty() ? "No announcements found."
                    : result.totalElements() + " announcement(s)");
            applyFilter();
            updatePager();
        } catch (RestClientException | IllegalStateException ex) {
            currentPage = List.of();
            announcements.setItems(List.of());
            status.setText("Announcements could not be loaded.");
            totalPages = 0;
            updatePager();
            Notification.show("Announcements could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private Component readAction(Map<String, Object> row) {
        boolean needsAcknowledgement = Boolean.TRUE.equals(row.get("acknowledgementRequired"))
                && row.get("acknowledgedAt") == null;
        if (row.get("readAt") != null && !needsAcknowledgement) {
            return new Span("Read");
        }
        return new Button(needsAcknowledgement ? "Acknowledge" : "Mark as read",
                event -> markAsRead(row, needsAcknowledgement));
    }

    private void markAsRead(Map<String, Object> row, boolean acknowledge) {
        if (!(row.get("id") instanceof Number id)) {
            Notification.show("The announcement identifier is invalid.",
                    4000, Notification.Position.TOP_CENTER);
            return;
        }
        try {
            apiClient.markAnnouncementRead(id.longValue(), acknowledge);
            Notification.show(acknowledge ? "Announcement acknowledged." : "Announcement marked as read.",
                    2500, Notification.Position.TOP_CENTER);
            loadPage(page);
        } catch (RestClientException | IllegalStateException ex) {
            Notification.show("Announcement status could not be updated. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void applyFilter() {
        String query = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        announcements.setItems(currentPage.stream()
                .filter(row -> query.isEmpty()
                        || contains(row.get("title"), query)
                        || contains(row.get("message"), query)
                        || contains(row.get("category"), query))
                .toList());
    }

    private void updatePager() {
        previous.setEnabled(totalPages > 0 && page > 0);
        next.setEnabled(totalPages > 0 && page + 1 < totalPages);
        pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
    }

    static AnnouncementPage parsePage(Map<String, Object> response) {
        Object content = response.get("content");
        Object pageInfo = response.get("page");
        if (!(content instanceof List<?> rows) || !(pageInfo instanceof Map<?, ?> metadata)
                || !(metadata.get("totalPages") instanceof Number pages)
                || !(metadata.get("totalElements") instanceof Number totalElements)) {
            throw new IllegalStateException("Backend returned an invalid paginated announcement response");
        }
        List<Map<String, Object>> announcements = rows.stream()
                .map(AnnouncementFeedView::parseRow)
                .toList();
        return new AnnouncementPage(announcements, pages.intValue(), totalElements.longValue());
    }

    private static Map<String, Object> parseRow(Object row) {
        if (!(row instanceof Map<?, ?> values)) {
            throw new IllegalStateException("Backend returned an invalid announcement entry");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (String field : DISPLAY_FIELDS) {
            if (values.containsKey(field)) {
                result.put(field, values.get(field));
            }
        }
        return result;
    }

    private static boolean contains(Object value, String query) {
        return value != null && value.toString().toLowerCase(Locale.ROOT).contains(query);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    record AnnouncementPage(List<Map<String, Object>> announcements, int totalPages, long totalElements) {}
}
