package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;

@Route(value = "change-password", layout = MainLayout.class)
@PageTitle("Change Password | KVG CAMPUS 360")
public class ChangePasswordView extends VerticalLayout {

    public ChangePasswordView(BackendApiClient apiClient) {
        setPadding(true);
        setMaxWidth("480px");
        add(new H2("Change Password"));
        add(new Paragraph("Minimum 12 characters required. Changing your password revokes older refresh sessions."));

        PasswordField currentPass = new PasswordField("Current Password");
        currentPass.setWidthFull();
        PasswordField newPass = new PasswordField("New Password");
        newPass.setWidthFull();
        PasswordField confirmPass = new PasswordField("Confirm New Password");
        confirmPass.setWidthFull();

        Button saveBtn = new Button("Update Password", e -> {
            if (!newPass.getValue().equals(confirmPass.getValue())) {
                Notification.show("New password and confirmation do not match.", 4000, Notification.Position.TOP_CENTER);
                return;
            }
            if (newPass.getValue().length() < 12) {
                Notification.show("New password must be at least 12 characters.", 4000, Notification.Position.TOP_CENTER);
                return;
            }
            try {
                apiClient.changePassword(currentPass.getValue(), newPass.getValue());
                currentPass.clear();
                newPass.clear();
                confirmPass.clear();
                Notification.show("Password updated successfully.", 3500, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Password update failed: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(currentPass, newPass, confirmPass, saveBtn);
    }
}
