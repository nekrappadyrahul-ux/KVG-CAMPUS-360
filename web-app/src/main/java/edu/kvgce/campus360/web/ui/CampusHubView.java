package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.Map;

@Route(value = "campus", layout = MainLayout.class)
@PageTitle("Campus Hub | KVG CAMPUS 360")
public class CampusHubView extends VerticalLayout {

    public CampusHubView(BackendApiClient apiClient) {
        setPadding(true);
        add(new H2("Service Requests & Notifications"));

        TextField category = new TextField("Category");
        category.setValue("ACADEMIC");
        TextField subject = new TextField("Subject");
        subject.setWidth("400px");
        TextArea description = new TextArea("Description");
        description.setWidth("400px");
        Checkbox sensitive = new Checkbox("Confidential / Sensitive Grievance", false);
        Pre myList = new Pre();

        Button submitBtn = new Button("Submit Ticket", e -> {
            try {
                apiClient.submitServiceRequest(Map.of(
                        "category", category.getValue(),
                        "subject", subject.getValue(),
                        "description", description.getValue(),
                        "sensitive", sensitive.getValue()
                ));
                Notification.show("Service request submitted.", 3000, Notification.Position.TOP_CENTER);
                myList.setText(apiClient.myServiceRequests().toString());
            } catch (Exception ex) {
                Notification.show("Failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        if (apiClient.isAuthenticated()) {
            try {
                myList.setText(apiClient.myServiceRequests().toString());
            } catch (Exception ignored) {}
        }

        add(category, subject, description, sensitive, submitBtn, myList);
    }
}
