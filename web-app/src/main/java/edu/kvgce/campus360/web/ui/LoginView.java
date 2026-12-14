package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;

@Route("login")
@PageTitle("Sign In | KVG CAMPUS 360")
public class LoginView extends VerticalLayout {

    public LoginView(BackendApiClient apiClient) {
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        getStyle().set("background", "linear-gradient(135deg, #0f2d5c 0%, #1d4f91 100%)");

        VerticalLayout card = new VerticalLayout();
        card.setWidth("400px");
        card.getStyle()
                .set("background", "#ffffff")
                .set("border-radius", "12px")
                .set("padding", "32px")
                .set("box-shadow", "0 12px 32px rgba(0,0,0,0.2)");

        H1 title = new H1("KVG CAMPUS 360");
        title.getStyle().set("color", "#0f2d5c").set("margin", "0").set("font-size", "24px");
        Paragraph sub = new Paragraph("K.V.G. College of Engineering, Sullia (VTU)");
        sub.getStyle().set("color", "#4a607a").set("margin-top", "4px");

        TextField identifier = new TextField("Username or Official Email");
        identifier.setWidthFull();
        PasswordField password = new PasswordField("Password");
        password.setWidthFull();

        Button loginBtn = new Button("Sign In", e -> {
            try {
                apiClient.login(identifier.getValue(), password.getValue());
                UI.getCurrent().navigate(apiClient.isMustChangePassword() ? "change-password" : "");
            } catch (Exception ex) {
                Notification.show("Login failed: check credentials or account lock status.",
                        4000, Notification.Position.TOP_CENTER);
            }
        });
        loginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginBtn.setWidthFull();

        card.add(title, sub, identifier, password, loginBtn);
        add(card);
    }
}
