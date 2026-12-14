package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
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
        if (apiClient.hasAnyPermission("ANNOUNCEMENT_PUBLISH_COLLEGE", "ANNOUNCEMENT_PUBLISH_SCOPED")) {
            add(buildComposer());
        }
        add(filters, status, announcements, new HorizontalLayout(previous, pageStatus, next));
        loadPage(0);
    }

    private Component buildComposer() {
        IntegerField collegeId = new IntegerField("College ID");
        collegeId.setValue(1);
        TextField title = new TextField("Title");
        title.setWidthFull();
        ComboBox<String> category = new ComboBox<>("Category",
                "GENERAL", "ACADEMIC", "EXAMINATION", "ATTENDANCE", "HOLIDAY", "EMERGENCY",
                "HOSTEL", "PLACEMENT", "SPORTS", "EVENTS", "FEES", "IMPORTANT_NOTICE");
        category.setValue("ACADEMIC");
        ComboBox<String> priority = new ComboBox<>("Priority", "LOW", "NORMAL", "HIGH", "URGENT");
        priority.setValue("NORMAL");
        ComboBox<String> audienceType = new ComboBox<>("Audience",
                "ENTIRE_COLLEGE", "PRINCIPAL_ADMIN", "ALL_STAFF", "ALL_FACULTY",
                "DEPARTMENT", "DEPARTMENT_YEAR", "DEPARTMENT_SEMESTER", "SECTION",
                "ALL_PARENTS", "HOSTEL_RESIDENTS", "EXAMINATION_USERS", "PLACEMENT_USERS");
        audienceType.setValue("ENTIRE_COLLEGE");
        IntegerField departmentId = new IntegerField("Department ID (optional)");
        IntegerField sectionId = new IntegerField("Section ID (optional)");
        Checkbox includeParents = new Checkbox("Include Parents");
        Checkbox publishNow = new Checkbox("Publish Immediately", true);
        Checkbox pinned = new Checkbox("Pin Announcement");
        TextArea message = new TextArea("Message");
        message.setWidthFull();

        Span previewLabel = new Span();
        Button previewBtn = new Button("Preview Audience", e -> {
            try {
                Map<String, Object> target = new LinkedHashMap<>();
                target.put("audienceType", audienceType.getValue());
                target.put("departmentId", departmentId.getValue() == null ? null : departmentId.getValue().longValue());
                target.put("sectionId", sectionId.getValue() == null ? null : sectionId.getValue().longValue());
                target.put("includeParents", Boolean.TRUE.equals(includeParents.getValue()));
                Map<String, Object> res = apiClient.previewAnnouncementAudience(
                        collegeId.getValue() == null ? 1L : collegeId.getValue().longValue(), List.of(target));
                previewLabel.setText("Estimated recipients: " + res.get("estimatedRecipients"));
            } catch (Exception ex) {
                Notification.show("Preview failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        Button publishBtn = new Button("Create Announcement", e -> {
            try {
                Map<String, Object> target = new LinkedHashMap<>();
                target.put("audienceType", audienceType.getValue());
                target.put("departmentId", departmentId.getValue() == null ? null : departmentId.getValue().longValue());
                target.put("sectionId", sectionId.getValue() == null ? null : sectionId.getValue().longValue());
                target.put("includeParents", Boolean.TRUE.equals(includeParents.getValue()));
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("collegeId", collegeId.getValue() == null ? 1L : collegeId.getValue().longValue());
                payload.put("title", title.getValue());
                payload.put("message", message.getValue());
                payload.put("category", category.getValue());
                payload.put("priority", priority.getValue());
                payload.put("pinned", Boolean.TRUE.equals(pinned.getValue()));
                payload.put("acknowledgementRequired", false);
                payload.put("publishImmediately", Boolean.TRUE.equals(publishNow.getValue()));
                payload.put("sendEmailNotification", false);
                payload.put("targets", List.of(target));
                apiClient.createAnnouncement(payload);
                Notification.show("Announcement saved.", 3000, Notification.Position.TOP_CENTER);
                title.clear();
                message.clear();
                loadPage(0);
            } catch (Exception ex) {
                Notification.show("Failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });

        VerticalLayout form = new VerticalLayout(
                new HorizontalLayout(collegeId, category, priority, audienceType),
                new HorizontalLayout(departmentId, sectionId, includeParents, publishNow, pinned),
                title, message,
                new HorizontalLayout(previewBtn, publishBtn, previewLabel));
        form.setPadding(false);
        return new Details("Publish New Announcement", form);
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
