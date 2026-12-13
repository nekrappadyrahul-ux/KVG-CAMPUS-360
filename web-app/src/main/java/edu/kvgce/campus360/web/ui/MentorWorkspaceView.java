package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "mentor-workspace", layout = MainLayout.class)
@PageTitle("Mentor Dashboard | KVG CAMPUS 360")
public class MentorWorkspaceView extends VerticalLayout implements BeforeEnterObserver {

    private static final String STUDENT_READ_MENTEES = "STUDENT_READ_MENTEES";
    private static final int PAGE_SIZE = 20;
    private static final List<String> VISIBLE_FIELDS = List.of(
            "studentName", "studentUsn", "assignmentType", "effectiveFrom", "effectiveTo", "active");

    private final BackendApiClient apiClient;
    private final Grid<Map<String, Object>> mentees = new Grid<>();
    private final Span total = new Span();
    private final Span pageStatus = new Span();
    private int page;
    private String searchText = "";
    private final Button previous = new Button("Previous", event -> setPage(page - 1));
    private final Button next = new Button("Next", event -> setPage(page + 1));
    private List<Map<String, Object>> allMentees = List.of();
    private List<Map<String, Object>> filteredMentees = List.of();

    public MentorWorkspaceView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        add(new H2("Mentor Dashboard"));

        TextField search = new TextField("Search students");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> {
            searchText = event.getValue();
            page = 0;
            applyFilter();
        });

        mentees.addColumn(row -> text(row.get("studentName"))).setHeader("Student").setFlexGrow(1);
        mentees.addColumn(row -> text(row.get("studentUsn"))).setHeader("USN").setAutoWidth(true);
        mentees.addColumn(row -> text(row.get("assignmentType"))).setHeader("Assignment").setAutoWidth(true);
        mentees.addColumn(row -> text(row.get("effectiveFrom"))).setHeader("Effective from").setAutoWidth(true);
        mentees.addColumn(row -> text(row.get("effectiveTo"))).setHeader("Effective to").setAutoWidth(true);
        mentees.addColumn(row -> Boolean.TRUE.equals(row.get("active")) ? "Active" : "Inactive")
                .setHeader("Status").setAutoWidth(true);
        mentees.setWidthFull();

        add(new H3("Assigned mentees"), total, search, mentees, new HorizontalLayout(previous, pageStatus, next));
        if (apiClient.hasAnyPermission(STUDENT_READ_MENTEES)) {
            loadMentees();
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.hasAnyPermission(STUDENT_READ_MENTEES)) {
            event.rerouteTo(DashboardView.class);
        }
    }

    private void loadMentees() {
        total.setText("Loading assigned mentees...");
        try {
            allMentees = apiClient.myMentees().stream()
                    .map(MentorWorkspaceView::mentorDisplayRecord)
                    .toList();
            total.setText("Active mentees: " + allMentees.size());
            applyFilter();
        } catch (RestClientException | IllegalStateException ex) {
            allMentees = List.of();
            filteredMentees = List.of();
            total.setText("Mentee list could not be loaded.");
            applyPage();
            Notification.show("Mentee list could not be loaded. Please try again.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private void applyFilter() {
        String query = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        filteredMentees = allMentees.stream()
                .filter(row -> query.isEmpty() || VISIBLE_FIELDS.stream()
                        .map(row::get)
                        .filter(value -> value != null)
                        .anyMatch(value -> value.toString().toLowerCase(Locale.ROOT).contains(query)))
                .toList();
        int pages = pageCount();
        if (pages > 0 && page >= pages) {
            page = pages - 1;
        }
        applyPage();
    }

    private void setPage(int requestedPage) {
        page = requestedPage;
        applyPage();
    }

    private void applyPage() {
        int start = Math.min(page * PAGE_SIZE, filteredMentees.size());
        int end = Math.min(start + PAGE_SIZE, filteredMentees.size());
        mentees.setItems(new ArrayList<>(filteredMentees.subList(start, end)));
        int pages = pageCount();
        pageStatus.setText(pages == 0 ? "No pages" : "Page " + (page + 1) + " of " + pages);
        previous.setEnabled(page > 0);
        next.setEnabled(pages > 0 && page + 1 < pages);
    }

    static Map<String, Object> mentorDisplayRecord(Map<String, Object> assignment) {
        Map<String, Object> displayRecord = new LinkedHashMap<>();
        VISIBLE_FIELDS.forEach(field -> {
            if (assignment.containsKey(field)) {
                displayRecord.put(field, assignment.get(field));
            }
        });
        return displayRecord;
    }

    private int pageCount() {
        return (filteredMentees.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
