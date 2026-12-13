package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClientException;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | KVG CAMPUS 360")
public class DashboardView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final FlexLayout cards = new FlexLayout();
    private final Span scope = new Span();

    public DashboardView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("background", "#f7f9fc");

        H2 heading = new H2(dashboardTitle(apiClient.currentRoles()));
        heading.getStyle().set("margin", "0");
        scope.getStyle()
                .set("color", "#4a607a")
                .set("font-size", "13px");
        Button refresh = new Button("Refresh", event -> loadSummary());
        refresh.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        HorizontalLayout header = new HorizontalLayout(new VerticalLayout(heading, scope), refresh);
        header.setWidthFull();
        header.setAlignItems(Alignment.CENTER);
        header.expand(header.getComponentAt(0));

        cards.setWidthFull();
        cards.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        cards.getStyle().set("gap", "16px");
        add(header, cards);
        loadSummary();
    }

    private void loadSummary() {
        scope.setText("Loading live metrics...");
        cards.removeAll();
        try {
            Map<String, Object> summary = apiClient.getDashboardSummary();
            scope.setText("Live metrics · " + summary.getOrDefault("scope", "ACCOUNT") + " scope");
            summary.forEach((key, value) -> {
                if (!"username".equals(key) && !"roles".equals(key) && !"scope".equals(key)
                        && !"studentId".equals(key)) {
                    cards.add(metricCard(key, value));
                }
            });
            if (cards.getComponentCount() == 0) {
                Span empty = new Span("No dashboard metrics are available for this account.");
                empty.getStyle().set("color", "#5d6e83");
                cards.add(empty);
            }
        } catch (RestClientException | IllegalStateException ex) {
            scope.setText("Dashboard unavailable");
            Notification.show("Dashboard data could not be loaded. Please refresh or contact support.",
                    4000, Notification.Position.TOP_CENTER);
        }
    }

    private static VerticalLayout metricCard(String key, Object value) {
        VerticalLayout card = new VerticalLayout();
        card.setPadding(true);
        card.setSpacing(false);
        card.getStyle()
                .set("background", "#ffffff")
                .set("border", "1px solid #e1e8f0")
                .set("border-radius", "12px")
                .set("box-shadow", "0 2px 8px rgba(15,45,92,0.04)")
                .set("flex", "1 1 210px")
                .set("min-width", "190px");
        Span label = new Span(humanize(key));
        label.getStyle().set("color", "#5d6e83").set("font-size", "13px");
        Span number = new Span(String.valueOf(value));
        number.getStyle().set("font-size", "26px").set("font-weight", "700").set("color", "#0f2d5c");
        card.add(label, number);
        return card;
    }

    private static String dashboardTitle(List<String> roles) {
        Map<String, String> titles = Map.of(
                "SUPER_ADMIN", "Super Admin Dashboard",
                "PRINCIPAL", "Principal Dashboard",
                "REGISTRAR", "Registrar Dashboard",
                "HOD", "Department Dashboard",
                "FACULTY", "Faculty Dashboard",
                "MENTOR", "Mentor Dashboard",
                "STUDENT", "Student Dashboard",
                "PARENT", "Parent Dashboard"
        );
        return List.of("SUPER_ADMIN", "PRINCIPAL", "REGISTRAR", "HOD", "FACULTY", "MENTOR", "STUDENT", "PARENT")
                .stream().filter(roles::contains).map(titles::get).findFirst().orElse("My Dashboard");
    }

    private static String humanize(String key) {
        String spaced = key.replaceAll("([a-z])([A-Z])", "$1 $2");
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
