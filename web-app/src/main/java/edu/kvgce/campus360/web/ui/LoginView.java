package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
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
        addClassName("kvg-auth-bg");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("kvg-auth-card");
        card.setSpacing(true);

        Span badge = new Span("KVGCE SULLIA · VTU ERP");
        badge.addClassName("kvg-badge-pill");

        H1 title = new H1("KVG CAMPUS 360");
        title.getStyle().set("color", "#0f2d5c").set("margin", "6px 0 0 0").set("font-size", "26px");
        Paragraph sub = new Paragraph("One College. One Platform. Every Academic & Campus Service.");
        sub.getStyle().set("color", "#64748b").set("margin", "0 0 8px 0").set("font-size", "13px");

        TextField identifier = new TextField("Username or Official Email");
        identifier.setPrefixComponent(VaadinIcon.USER.create());
        identifier.setWidthFull();
        identifier.setRequiredIndicatorVisible(true);

        PasswordField password = new PasswordField("Password");
        password.setPrefixComponent(VaadinIcon.LOCK.create());
        password.setWidthFull();
        password.setRequiredIndicatorVisible(true);

        Button loginBtn = new Button("Sign In", VaadinIcon.SIGN_IN.create(), e -> {
            try {
                apiClient.login(identifier.getValue(), password.getValue());
                UI.getCurrent().navigate(apiClient.isMustChangePassword() ? "change-password" : "");
            } catch (Exception ex) {
                e.getSource().setEnabled(true);
                Notification.show("Login failed: check credentials or account lock status.",
                        4000, Notification.Position.TOP_CENTER);
            }
        });
        loginBtn.setDisableOnClick(true);
        loginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginBtn.addClickShortcut(Key.ENTER);
        loginBtn.setWidthFull();
        loginBtn.getStyle().set("margin-top", "8px");

        card.add(badge, title, sub, identifier, password, loginBtn);
        add(card);
    }
}
