package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.util.List;
import java.util.Map;

@Route(value = "campus-ops", layout = MainLayout.class)
@PageTitle("Hostel, Library, Labs & Placements | KVG CAMPUS 360")
public class CampusOperationsView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();
    private Long defaultCollegeId = 1L;

    public CampusOperationsView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Hostels, Library, Laboratories & Placements"));

        if (!apiClient.isAuthenticated()) {
            return;
        }
        try {
            List<Map<String, Object>> colleges = apiClient.listColleges();
            if (!colleges.isEmpty() && colleges.get(0).get("id") instanceof Number n) {
                defaultCollegeId = n.longValue();
            }
        } catch (Exception ignored) {}

        Tab hosTab = new Tab("Hostels");
        Tab libTab = new Tab("Library Catalogue");
        Tab labTab = new Tab("Laboratories");
        Tab plcTab = new Tab("Placements");
        Tabs tabs = new Tabs(hosTab, libTab, labTab, plcTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == hosTab) showHostels();
            else if (e.getSelectedTab() == libTab) showLibrary();
            else if (e.getSelectedTab() == labTab) showLabs();
            else showPlacements();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showHostels();
    }

    private void showHostels() {
        content.removeAll();
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("code")).setHeader("Code").setAutoWidth(true);
        grid.addColumn(m -> m.get("name")).setHeader("Hostel Name").setFlexGrow(1);
        grid.addColumn(m -> m.get("hostelType")).setHeader("Type").setAutoWidth(true);

        Runnable load = () -> {
            try {
                grid.setItems(apiClient.listHostels(defaultCollegeId));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };

        if (apiClient.hasAnyPermission("HOSTEL_MANAGE")) {
            TextField code = new TextField("Code");
            TextField name = new TextField("Hostel Name");
            ComboBox<String> type = new ComboBox<>("Type");
            type.setItems("BOYS", "GIRLS");
            type.setValue("BOYS");
            Button addBtn = new Button("Add Hostel", ev -> {
                try {
                    apiClient.createHostel(Map.of(
                            "collegeId", defaultCollegeId,
                            "code", code.getValue().trim(),
                            "name", name.getValue().trim(),
                            "hostelType", type.getValue()));
                    load.run();
                    Notification.show("Hostel created.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            content.add(new HorizontalLayout(code, name, type, addBtn));
        }

        content.add(grid);
        load.run();
    }

    private void showLibrary() {
        content.removeAll();
        TextField query = new TextField("Search Book Title");
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("title")).setHeader("Title").setFlexGrow(1);
        grid.addColumn(m -> m.get("author")).setHeader("Author").setFlexGrow(1);
        grid.addColumn(m -> m.get("isbn")).setHeader("ISBN").setAutoWidth(true);

        Runnable load = () -> {
            try {
                grid.setItems(apiClient.listBooks(defaultCollegeId, query.getValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };
        Button searchBtn = new Button("Search", ev -> load.run());
        content.add(new HorizontalLayout(query, searchBtn));

        if (apiClient.hasAnyPermission("LIBRARY_MANAGE")) {
            TextField title = new TextField("Book Title");
            TextField author = new TextField("Author");
            TextField isbn = new TextField("ISBN");
            Button addBtn = new Button("Add Book", ev -> {
                try {
                    apiClient.addBook(Map.of(
                            "collegeId", defaultCollegeId,
                            "title", title.getValue().trim(),
                            "author", author.getValue().trim(),
                            "isbn", isbn.getValue().trim(),
                            "digital", false));
                    load.run();
                    Notification.show("Book added.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                }
            });
            addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            content.add(new HorizontalLayout(title, author, isbn, addBtn));
        }

        content.add(grid);
        load.run();
    }

    private void showLabs() {
        content.removeAll();
        IntegerField labId = new IntegerField("Laboratory ID");
        labId.setValue(1);
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("code")).setHeader("Code").setAutoWidth(true);
        grid.addColumn(m -> m.get("name")).setHeader("Equipment").setFlexGrow(1);
        grid.addColumn(m -> m.get("condition")).setHeader("Condition").setAutoWidth(true);
        Button loadBtn = new Button("Load Equipment", ev -> {
            try {
                grid.setItems(apiClient.listLabEquipment(labId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        content.add(new HorizontalLayout(labId, loadBtn), grid);
    }

    private void showPlacements() {
        content.removeAll();
        IntegerField ayId = new IntegerField("Academic Year ID");
        ayId.setValue(1);
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("company")).setHeader("Company").setFlexGrow(1);
        grid.addColumn(m -> m.get("driveTitle")).setHeader("Drive Title").setFlexGrow(1);
        grid.addColumn(m -> m.get("packageLpa")).setHeader("Package (LPA)").setAutoWidth(true);
        Button loadBtn = new Button("Load Drives", ev -> {
            try {
                grid.setItems(apiClient.listPlacementDrives(ayId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        content.add(new HorizontalLayout(ayId, loadBtn), grid);
    }
}
