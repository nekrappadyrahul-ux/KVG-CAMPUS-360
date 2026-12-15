package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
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
        setSizeFull();
        setPadding(true);
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.START);

        VerticalLayout card = new VerticalLayout();
        card.addClassName("kvg-card");
        card.setMaxWidth("520px");
        card.setWidthFull();
        card.getStyle().set("margin-top", "24px");

        Span badge = new Span("ACCOUNT SECURITY");
        badge.addClassName("kvg-badge-pill");
        H2 heading = new H2("Change Password");
        heading.getStyle().set("margin", "6px 0 0 0").set("color", "#0f2d5c");
        Paragraph info = new Paragraph("Minimum 12 characters required. Updating your password revokes older refresh sessions.");
        info.getStyle().set("color", "#64748b").set("font-size", "13px").set("margin", "0");

        card.add(badge, heading, info);

        if (apiClient.isMustChangePassword()) {
            Div alert = new Div();
            alert.addClassName("kvg-alert-banner");
            alert.setWidthFull();
            alert.setText("Security action required: You must update your temporary password before accessing the dashboard.");
            card.add(alert);
        }

        PasswordField currentPass = new PasswordField("Current Password");
        currentPass.setPrefixComponent(VaadinIcon.LOCK.create());
        currentPass.setWidthFull();
        currentPass.setRequiredIndicatorVisible(true);

        PasswordField newPass = new PasswordField("New Password (12+ characters)");
        newPass.setPrefixComponent(VaadinIcon.KEY.create());
        newPass.setWidthFull();
        newPass.setRequiredIndicatorVisible(true);

        PasswordField confirmPass = new PasswordField("Confirm New Password");
        confirmPass.setPrefixComponent(VaadinIcon.CHECK.create());
        confirmPass.setWidthFull();
        confirmPass.setRequiredIndicatorVisible(true);

        Button saveBtn = new Button("Update Password & Continue", VaadinIcon.CHECK_CIRCLE.create(), e -> {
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
                Notification.show("Password updated successfully.", 3000, Notification.Position.TOP_CENTER);
                UI.getCurrent().navigate("");
            } catch (Exception ex) {
                Notification.show("Password update failed: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.addClickShortcut(Key.ENTER);
        saveBtn.setWidthFull();
        saveBtn.getStyle().set("margin-top", "8px");

        card.add(currentPass, newPass, confirmPass, saveBtn);
        add(card);
    }
}
