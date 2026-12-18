package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Route(value = "campus", layout = MainLayout.class)
@PageTitle("Service Requests & Grievances | KVG CAMPUS 360")
public class CampusHubView extends VerticalLayout {

    public CampusHubView(BackendApiClient apiClient) {
        setSizeFull();
        setPadding(true);
        setSpacing(true);
        add(new H2("Service Requests & Grievances"));

        ComboBox<String> category = new ComboBox<>("Category",
                "ACADEMIC", "ATTENDANCE", "EXAMINATION", "FEES", "HOSTEL",
                "LIBRARY", "LABORATORY", "TRANSPORT", "IT_SUPPORT", "MAINTENANCE", "GENERAL");
        category.setValue("ACADEMIC");
        TextField subject = new TextField("Subject");
        subject.setWidthFull();
        subject.setRequiredIndicatorVisible(true);
        TextArea description = new TextArea("Description");
        description.setWidthFull();
        description.setRequiredIndicatorVisible(true);
        Checkbox sensitive = new Checkbox("Confidential / Sensitive Grievance", false);

        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(r -> Objects.toString(r.get("id"), "")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(r -> Objects.toString(r.get("ticketNumber"), "")).setHeader("Ticket #").setAutoWidth(true);
        grid.addColumn(r -> Objects.toString(r.get("category"), "")).setHeader("Category").setAutoWidth(true);
        grid.addColumn(r -> Objects.toString(r.get("subject"), "")).setHeader("Subject").setFlexGrow(1);
        grid.addColumn(r -> Objects.toString(r.get("status"), "")).setHeader("Status").setAutoWidth(true);
        grid.addColumn(r -> Boolean.TRUE.equals(r.get("sensitive")) ? "Yes" : "No").setHeader("Sensitive").setAutoWidth(true);
        grid.addColumn(r -> Objects.toString(r.get("createdAt"), "")).setHeader("Submitted").setAutoWidth(true);
        grid.setWidthFull();

        Span statusLabel = new Span();
        Runnable refresh = () -> {
            try {
                List<Map<String, Object>> rows = apiClient.myServiceRequests();
                grid.setItems(rows);
                statusLabel.setText(rows.size() + " ticket(s)");
            } catch (Exception ex) {
                statusLabel.setText("Unable to load tickets: " + ex.getMessage());
            }
        };

        Button submitBtn = new Button("Submit Ticket", e -> {
            String subj = subject.getValue() == null ? "" : subject.getValue().trim();
            String desc = description.getValue() == null ? "" : description.getValue().trim();
            if (subj.isEmpty() || desc.isEmpty()) {
                Notification.show("Subject and description are required.", 3500, Notification.Position.TOP_CENTER);
                return;
            }
            try {
                apiClient.submitServiceRequest(Map.of(
                        "category", category.getValue(),
                        "subject", subj,
                        "description", desc,
                        "sensitive", Boolean.TRUE.equals(sensitive.getValue())
                ));
                Notification.show("Service request submitted.", 3000, Notification.Position.TOP_CENTER);
                subject.clear();
                description.clear();
                refresh.run();
            } catch (Exception ex) {
                Notification.show("Failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout submitForm = new VerticalLayout(category, subject, description,
                new HorizontalLayout(sensitive, submitBtn));
        submitForm.setPadding(false);
        Details submitDetails = new Details("Submit New Service Request / Grievance", submitForm);
        submitDetails.setOpened(true);
        add(submitDetails);

        List<String> roles = apiClient.currentRoles();
        if (apiClient.hasAnyPermission("SERVICE_REQUEST_HANDLE")
                || roles.contains("SUPER_ADMIN") || roles.contains("PRINCIPAL")) {
            IntegerField ticketId = new IntegerField("Ticket ID");
            ComboBox<String> nextStatus = new ComboBox<>("New Status",
                    "ASSIGNED", "UNDER_REVIEW", "ACTION_TAKEN", "RESOLVED", "CLOSED");
            nextStatus.setValue("UNDER_REVIEW");
            IntegerField assigneeId = new IntegerField("Assign User ID (optional)");
            Button updateBtn = new Button("Update Ticket Status", ev -> {
                if (ticketId.getValue() == null || nextStatus.getValue() == null) {
                    Notification.show("Select a Ticket ID and status.", 3000, Notification.Position.TOP_CENTER);
                    return;
                }
                try {
                    apiClient.updateServiceRequestStatus(
                            ticketId.getValue().longValue(),
                            nextStatus.getValue(),
                            assigneeId.getValue() == null ? null : assigneeId.getValue().longValue());
                    Notification.show("Ticket status updated.", 3000, Notification.Position.TOP_CENTER);
                    refresh.run();
                } catch (Exception ex) {
                    Notification.show("Update failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            grid.asSingleSelect().addValueChangeListener(ev -> {
                if (ev.getValue() != null && ev.getValue().get("id") instanceof Number n) {
                    ticketId.setValue(n.intValue());
                }
            });
            HorizontalLayout adminBar = new HorizontalLayout(ticketId, nextStatus, assigneeId, updateBtn);
            adminBar.setAlignItems(Alignment.END);
            add(new Details("Staff / Principal Ticket Resolution", adminBar));
        }

        if (apiClient.isAuthenticated()) {
            refresh.run();
        }
        add(statusLabel, grid);
    }
}
