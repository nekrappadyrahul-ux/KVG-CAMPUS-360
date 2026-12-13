package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.Map;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | KVG CAMPUS 360")
public class DashboardView extends VerticalLayout {

    public DashboardView(BackendApiClient apiClient) {
        setPadding(true);
        setSpacing(true);
        add(new H2("Institutional Dashboard"));

        if (!apiClient.isAuthenticated()) {
            return;
        }

        try {
            Map<String, Object> summary = apiClient.getDashboardSummary();
            FlexLayout cards = new FlexLayout();
            cards.setFlexWrap(FlexLayout.FlexWrap.WRAP);
            cards.getStyle().set("gap", "16px");

            summary.forEach((key, val) -> {
                if (!"username".equals(key) && !"roles".equals(key)) {
                    VerticalLayout card = new VerticalLayout();
                    card.setWidth("210px");
                    card.getStyle()
                            .set("background", "#f5f8fc")
                            .set("border", "1px solid #d7e2f0")
                            .set("border-radius", "10px")
                            .set("padding", "14px");
                    H4 label = new H4(key);
                    label.getStyle().set("margin", "0").set("color", "#4a607a").set("font-size", "12px");
                    Span value = new Span(String.valueOf(val));
                    value.getStyle().set("font-size", "22px").set("font-weight", "bold").set("color", "#0f2d5c");
                    card.add(label, value);
                    cards.add(card);
                }
            });
            add(cards);
        } catch (Exception ex) {
            add(new Span("Unable to load dashboard summary: " + ex.getMessage()));
        }
    }
}
