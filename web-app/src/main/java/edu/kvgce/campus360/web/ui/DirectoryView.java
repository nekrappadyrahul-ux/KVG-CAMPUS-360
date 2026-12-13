package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.Map;

@Route(value = "directory", layout = MainLayout.class)
@PageTitle("Directory & Search | KVG CAMPUS 360")
public class DirectoryView extends VerticalLayout {

    public DirectoryView(BackendApiClient apiClient) {
        setPadding(true);
        add(new H2("Permission-Aware Global Search"));

        TextField query = new TextField("Search USN, Name, Staff, Department, or Subject");
        query.setWidth("420px");
        Pre resultsArea = new Pre();

        Button searchBtn = new Button("Search", e -> {
            try {
                Map<String, Object> res = apiClient.globalSearch(query.getValue());
                resultsArea.setText(res.toString());
            } catch (Exception ex) {
                Notification.show("Search failed: " + ex.getMessage(), 3000, Notification.Position.TOP_CENTER);
            }
        });

        add(new HorizontalLayout(query, searchBtn), resultsArea);
    }
}
