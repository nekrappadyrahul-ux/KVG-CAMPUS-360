package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import edu.kvgce.campus360.web.client.BackendApiClient;

public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final BackendApiClient apiClient;

    public MainLayout(BackendApiClient apiClient) {
        this.apiClient = apiClient;

        H2 logo = new H2("KVG CAMPUS 360");
        logo.getStyle().set("font-size", "18px").set("margin", "0").set("color", "#0f2d5c");

        Span userBadge = new Span(apiClient.currentUsername() != null
                ? apiClient.currentUsername() + " " + apiClient.currentRoles()
                : "");
        userBadge.getStyle().set("color", "#4a607a").set("font-size", "13px");

        Button logoutBtn = new Button("Logout", e -> {
            apiClient.logout();
            UI.getCurrent().navigate("login");
        });

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logo, userBadge, logoutBtn);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(logo);
        header.setWidthFull();
        header.getStyle().set("padding", "8px 16px");
        addToNavbar(header);

        VerticalLayout nav = new VerticalLayout(
                new RouterLink("Dashboard", DashboardView.class),
                new RouterLink("VTU SGPA Calculator", AcademicsVtuView.class),
                new RouterLink("Global Directory & Search", DirectoryView.class),
                new RouterLink("Campus Hub & Requests", CampusHubView.class)
        );
        nav.setPadding(true);
        addToDrawer(nav);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!apiClient.isAuthenticated()) {
            event.rerouteTo(LoginView.class);
        }
    }
}
