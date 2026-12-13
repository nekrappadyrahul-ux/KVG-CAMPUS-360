package edu.kvgce.campus360.desktop;

import java.util.List;
import java.util.Map;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class KvgCampusDesktopApp extends Application {

    private final DesktopApiClient apiClient = new DesktopApiClient(
            System.getenv().getOrDefault("BACKEND_BASE_URL", "http://localhost:8080"));
    private Stage primaryStage;
    private BorderPane mainShell;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("KVG CAMPUS 360 — Desktop ERP");
        showLoginScene();
        stage.show();
    }

    private void showLoginScene() {
        VBox root = new VBox(12);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(36));
        root.setStyle("-fx-background-color: #0f2d5c;");

        VBox card = new VBox(10);
        card.setMaxWidth(360);
        card.setPadding(new Insets(24));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10;");

        Label title = new Label("KVG CAMPUS 360");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        Label sub = new Label("K.V.G. College of Engineering, Sullia (VTU)");
        sub.setStyle("-fx-text-fill: #4a607a;");

        TextField userField = new TextField();
        userField.setPromptText("Username or Email");
        PasswordField passField = new PasswordField();
        passField.setPromptText("Password");
        Label statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: #b00020;");

        Button loginBtn = new Button("Sign In");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setStyle("-fx-background-color: #0f2d5c; -fx-text-fill: white; -fx-font-weight: bold;");
        loginBtn.setOnAction(e -> {
            loginBtn.setDisable(true);
            new Thread(() -> {
                try {
                    apiClient.login(userField.getText(), passField.getText());
                    Platform.runLater(this::showMainShell);
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        statusLabel.setText("Login failed: " + ex.getMessage());
                        loginBtn.setDisable(false);
                    });
                }
            }).start();
        });

        card.getChildren().addAll(title, sub, userField, passField, loginBtn, statusLabel);
        root.getChildren().add(card);
        primaryStage.setScene(new Scene(root, 960, 640));
    }

    private void showMainShell() {
        mainShell = new BorderPane();

        HBox topBar = new HBox(12);
        topBar.setPadding(new Insets(12, 16, 12, 16));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setStyle("-fx-background-color: #0f2d5c;");
        Label headerTitle = new Label("KVG CAMPUS 360 — " + apiClient.getUsername());
        headerTitle.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button logoutBtn = new Button("Logout");
        logoutBtn.setOnAction(e -> {
            apiClient.logout();
            showLoginScene();
        });
        topBar.getChildren().addAll(headerTitle, spacer, logoutBtn);
        mainShell.setTop(topBar);

        VBox sidebar = new VBox(8);
        sidebar.setPadding(new Insets(16));
        sidebar.setPrefWidth(210);
        sidebar.setStyle("-fx-background-color: #f0f4fa;");
        Button dashBtn = navButton("Dashboard");
        Button vtuBtn = navButton("VTU Calculator");
        Button searchBtn = navButton("Global Search");
        Button ticketsBtn = navButton("Service Requests");
        dashBtn.setOnAction(e -> loadDashboardView());
        vtuBtn.setOnAction(e -> loadVtuCalculatorView());
        searchBtn.setOnAction(e -> loadSearchView());
        ticketsBtn.setOnAction(e -> loadServiceRequestsView());
        sidebar.getChildren().addAll(dashBtn, vtuBtn, searchBtn, ticketsBtn);
        mainShell.setLeft(sidebar);

        loadDashboardView();
        primaryStage.setScene(new Scene(mainShell, 1024, 680));
    }

    private Button navButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: white; -fx-border-color: #d0dceb;");
        return b;
    }

    private void loadDashboardView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Institutional Dashboard");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        TextArea output = new TextArea("Loading...");
        output.setEditable(false);
        box.getChildren().addAll(title, output);
        mainShell.setCenter(box);

        new Thread(() -> {
            try {
                Map<String, Object> summary = apiClient.getDashboardSummary();
                StringBuilder sb = new StringBuilder();
                summary.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
                Platform.runLater(() -> output.setText(sb.toString()));
            } catch (Exception ex) {
                Platform.runLater(() -> output.setText("Error: " + ex.getMessage()));
            }
        }).start();
    }

    private void loadVtuCalculatorView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        TextField svId = new TextField("1");
        svId.setPromptText("Scheme Version ID");
        TextField subCode = new TextField("BCS301");
        TextField credits = new TextField("4");
        TextField marks = new TextField("85");
        CheckBox passed = new CheckBox("Passed");
        passed.setSelected(true);
        Label result = new Label();
        Button calc = new Button("Compute SGPA");
        calc.setOnAction(e -> new Thread(() -> {
            try {
                Map<String, Object> res = apiClient.simulateSgpa(Map.of(
                        "schemeVersionId", Long.parseLong(svId.getText().trim()),
                        "subjects", List.of(Map.of(
                                "subjectCode", subCode.getText().trim(),
                                "credits", Double.parseDouble(credits.getText().trim()),
                                "zeroCredit", Double.parseDouble(credits.getText().trim()) == 0,
                                "totalMarks", Double.parseDouble(marks.getText().trim()),
                                "passed", passed.isSelected()))));
                Platform.runLater(() -> result.setText("SGPA: " + res.get("sgpa")
                        + " | Credits Earned: " + res.get("creditsEarned")));
            } catch (Exception ex) {
                Platform.runLater(() -> result.setText("Error: " + ex.getMessage()));
            }
        }).start());
        box.getChildren().addAll(new Label("VTU SGPA Simulator"), svId, subCode, credits, marks, passed, calc, result);
        mainShell.setCenter(box);
    }

    private void loadSearchView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        TextField q = new TextField();
        q.setPromptText("Search USN, Name, Staff, Department, Subject");
        TextArea output = new TextArea();
        output.setEditable(false);
        Button btn = new Button("Search");
        btn.setOnAction(e -> new Thread(() -> {
            try {
                Map<String, Object> res = apiClient.globalSearch(q.getText());
                Platform.runLater(() -> output.setText(res.toString()));
            } catch (Exception ex) {
                Platform.runLater(() -> output.setText("Error: " + ex.getMessage()));
            }
        }).start());
        box.getChildren().addAll(new Label("Global Search"), q, btn, output);
        mainShell.setCenter(box);
    }

    private void loadServiceRequestsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        TextField subject = new TextField();
        subject.setPromptText("Subject");
        TextArea desc = new TextArea();
        desc.setPromptText("Description");
        TextArea list = new TextArea();
        list.setEditable(false);
        Button submit = new Button("Submit Request");
        submit.setOnAction(e -> new Thread(() -> {
            try {
                apiClient.submitServiceRequest(Map.of(
                        "category", "GENERAL", "subject", subject.getText(),
                        "description", desc.getText(), "sensitive", false));
                List<Map<String, Object>> reqs = apiClient.myServiceRequests();
                Platform.runLater(() -> list.setText(reqs.toString()));
            } catch (Exception ex) {
                Platform.runLater(() -> list.setText("Error: " + ex.getMessage()));
            }
        }).start());
        box.getChildren().addAll(new Label("Service Requests"), subject, desc, submit, list);
        mainShell.setCenter(box);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
