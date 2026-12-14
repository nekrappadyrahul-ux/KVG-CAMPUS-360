package edu.kvgce.campus360.desktop;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ObservableList;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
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
                    Map<String, Object> res = apiClient.login(userField.getText(), passField.getText());
                    boolean mustChange = Boolean.TRUE.equals(res.get("mustChangePassword"))
                            || (res.get("user") instanceof Map<?, ?> u && Boolean.TRUE.equals(u.get("mustChangePassword")));
                    Platform.runLater(() -> {
                        showMainShell();
                        if (mustChange) {
                            showChangePasswordDialog();
                        }
                    });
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
        Button changePwdBtn = new Button("Change Password");
        changePwdBtn.setOnAction(e -> showChangePasswordDialog());
        Button logoutBtn = new Button("Logout");
        logoutBtn.setOnAction(e -> {
            logoutBtn.setDisable(true);
            new Thread(() -> {
                try {
                    apiClient.logout();
                    Platform.runLater(this::showLoginScene);
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        Alert alert = new Alert(Alert.AlertType.WARNING,
                                "The server could not confirm logout. The local session was cleared.");
                        alert.setHeaderText("Logout status");
                        alert.showAndWait();
                        showLoginScene();
                    });
                }
            }).start();
        });
        topBar.getChildren().addAll(headerTitle, spacer, changePwdBtn, logoutBtn);
        mainShell.setTop(topBar);

        VBox sidebar = new VBox(8);
        sidebar.setPadding(new Insets(16));
        sidebar.setPrefWidth(210);
        sidebar.setStyle("-fx-background-color: #f0f4fa;");
        Button dashBtn = navButton("Dashboard");
        Button vtuBtn = navButton("VTU Calculator");
        Button searchBtn = navButton("Global Search");
        Button ticketsBtn = navButton("Service Requests");
        Button notificationsBtn = navButton("Notifications");
        Button announcementsBtn = navButton("Announcements");
        Button campusOpsBtn = new Button("Timetable, Exam, Finance & Library");
        campusOpsBtn.setMaxWidth(Double.MAX_VALUE);
        campusOpsBtn.setStyle("-fx-background-color: white; -fx-border-color: #d0dceb;");
        dashBtn.setOnAction(e -> loadDashboardView());
        vtuBtn.setOnAction(e -> loadVtuCalculatorView());
        searchBtn.setOnAction(e -> loadSearchView());
        ticketsBtn.setOnAction(e -> loadServiceRequestsView());
        notificationsBtn.setOnAction(e -> loadNotificationsView());
        announcementsBtn.setOnAction(e -> loadAnnouncementsView());
        campusOpsBtn.setOnAction(e -> loadCampusServicesView());
        sidebar.getChildren().addAll(dashBtn, vtuBtn, searchBtn, ticketsBtn, announcementsBtn, notificationsBtn, campusOpsBtn);
        if (apiClient.hasAnyPermission("STAFF_READ", "STAFF_CREATE", "STUDENT_READ_ALL", "STUDENT_READ_DEPT", "STUDENT_CREATE")) {
            Button directoryBtn = navButton("Staff & Students");
            directoryBtn.setOnAction(e -> loadStaffStudentsView());
            sidebar.getChildren().add(directoryBtn);
        }
        if (apiClient.hasAnyPermission("ATTENDANCE_MARK", "MARKS_ENTER", "MARKS_LOCK", "TIMETABLE_READ")) {
            Button academicOpsBtn = navButton("Attendance & Marks");
            academicOpsBtn.setOnAction(e -> loadAcademicOpsView());
            sidebar.getChildren().add(academicOpsBtn);
        }
        if (apiClient.hasAnyPermission("STUDENT_READ_OWN", "PARENT_READ_LINKED")) {
            Button studentBtn = navButton(apiClient.hasAnyPermission("STUDENT_READ_OWN")
                    ? "My Student Record" : "Linked Students");
            studentBtn.setOnAction(e -> loadStudentWorkspace());
            sidebar.getChildren().add(studentBtn);
        }
        if (apiClient.hasAnyPermission("STUDENT_READ_MENTEES")) {
            Button mentorBtn = navButton("Mentor Dashboard");
            mentorBtn.setOnAction(e -> loadMentorWorkspace());
            sidebar.getChildren().add(mentorBtn);
        }
        if (apiClient.hasAnyPermission("PLATFORM_MANAGE", "BACKUP_MANAGE", "AUDIT_READ")) {
            Button healthBtn = navButton("System Health");
            healthBtn.setOnAction(e -> loadSystemHealthView());
            sidebar.getChildren().add(healthBtn);
        }
        if (apiClient.hasAnyPermission("AUDIT_READ")) {
            Button auditBtn = navButton("Audit Logs");
            auditBtn.setOnAction(e -> loadAuditLogsView());
            sidebar.getChildren().add(auditBtn);
        }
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
        Label title = new Label(dashboardTitle(apiClient.getRoles()));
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
        ComboBox<Map<String, Object>> scheme = new ComboBox<>();
        scheme.setPromptText("VTU Scheme");
        scheme.setConverter(new StringConverter<>() {
            @Override
            public String toString(Map<String, Object> row) {
                return row == null ? "" : Objects.toString(row.get("code"), "") + " · "
                        + Objects.toString(row.get("name"), "");
            }

            @Override
            public Map<String, Object> fromString(String value) {
                return null;
            }
        });
        ComboBox<Map<String, Object>> version = new ComboBox<>();
        version.setPromptText("Scheme version");
        version.setConverter(new StringConverter<>() {
            @Override
            public String toString(Map<String, Object> row) {
                return row == null ? "" : Objects.toString(row.get("versionCode"), "") + " · "
                        + Objects.toString(row.get("verificationStatus"), "");
            }

            @Override
            public Map<String, Object> fromString(String value) {
                return null;
            }
        });
        scheme.setPrefWidth(300);
        version.setPrefWidth(280);
        Label status = new Label("Loading VTU schemes...");
        scheme.valueProperty().addListener((observable, oldValue, selected) -> {
            version.getItems().clear();
            version.setValue(null);
            if (selected == null || !(selected.get("id") instanceof Number id)) {
                return;
            }
            status.setText("Loading scheme versions...");
            new Thread(() -> {
                try {
                    List<Map<String, Object>> available = apiClient.listSchemeVersions(id.longValue());
                    Platform.runLater(() -> {
                        if (scheme.getValue() == selected) {
                            version.setItems(FXCollections.observableArrayList(available));
                            status.setText(available.size() + " scheme version(s) loaded.");
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> status.setText("Scheme versions could not be loaded: " + ex.getMessage()));
                }
            }).start();
        });
        new Thread(() -> {
            try {
                List<Map<String, Object>> available = apiClient.listSchemes();
                Platform.runLater(() -> {
                    scheme.setItems(FXCollections.observableArrayList(available));
                    status.setText(available.isEmpty() ? "No VTU schemes are available."
                            : available.size() + " scheme(s) loaded.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("VTU schemes could not be loaded: " + ex.getMessage()));
            }
        }).start();

        TextField subCode = new TextField();
        subCode.setPromptText("Subject code");
        subCode.setMaxWidth(150);
        TextField credits = new TextField();
        credits.setPromptText("Credits (0–20)");
        credits.setMaxWidth(120);
        TextField marks = new TextField();
        marks.setPromptText("Marks (0–100)");
        marks.setMaxWidth(120);
        CheckBox passed = new CheckBox("Passed");
        TableView<Map<String, Object>> subjects = new TableView<>();
        subjects.getColumns().add(mapColumn("Subject", "subjectCode"));
        subjects.getColumns().add(mapColumn("Credits", "credits"));
        subjects.getColumns().add(mapColumn("Marks", "totalMarks"));
        subjects.getColumns().add(mapColumn("Passed", "passed"));
        subjects.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        subjects.setPrefHeight(180);
        TextArea result = new TextArea();
        result.setEditable(false);
        result.setPrefRowCount(8);
        Button add = new Button("Add subject");
        add.setOnAction(event -> {
            try {
                String code = subCode.getText().trim();
                double creditValue = Double.parseDouble(credits.getText().trim());
                double markValue = Double.parseDouble(marks.getText().trim());
                DesktopApiClient.simulatorPayload(1, List.of(
                        new DesktopApiClient.SimulatorSubject(code, creditValue, markValue, passed.isSelected())));
                subjects.getItems().add(Map.of("subjectCode", code, "credits", creditValue,
                        "totalMarks", markValue, "passed", passed.isSelected()));
                subCode.clear();
                credits.clear();
                marks.clear();
                passed.setSelected(false);
                result.clear();
            } catch (NumberFormatException ex) {
                status.setText("Enter valid numeric credits and marks.");
            } catch (IllegalArgumentException ex) {
                status.setText(ex.getMessage());
            }
        });
        Button remove = new Button("Remove selected subject");
        remove.setOnAction(event -> {
            Map<String, Object> selected = subjects.getSelectionModel().getSelectedItem();
            if (selected != null) {
                subjects.getItems().remove(selected);
                result.clear();
            }
        });
        Button calc = new Button("Compute SGPA");
        calc.setOnAction(event -> {
            Map<String, Object> selectedVersion = version.getValue();
            if (selectedVersion == null || !(selectedVersion.get("id") instanceof Number versionId)
                    || subjects.getItems().isEmpty()) {
                status.setText("Select a scheme version and add at least one subject.");
                return;
            }
            List<DesktopApiClient.SimulatorSubject> inputs = subjects.getItems().stream()
                    .map(row -> new DesktopApiClient.SimulatorSubject(
                            Objects.toString(row.get("subjectCode")),
                            ((Number) row.get("credits")).doubleValue(),
                            ((Number) row.get("totalMarks")).doubleValue(),
                            Boolean.TRUE.equals(row.get("passed"))))
                    .toList();
            Map<String, Object> payload;
            try {
                payload = DesktopApiClient.simulatorPayload(versionId.longValue(), inputs);
            } catch (Exception ex) {
                status.setText(ex.getMessage());
                return;
            }
            calc.setDisable(true);
            status.setText("Calculating with the VTU backend...");
            new Thread(() -> {
                try {
                    Map<String, Object> response = apiClient.simulateSgpa(payload);
                    Platform.runLater(() -> {
                        result.setText("SGPA: " + response.get("sgpa")
                                + "\nCredits earned: " + response.get("creditsEarned")
                                + "\nVerified scheme: " + response.get("schemeVerified")
                                + "\n\nBackend breakdown:\n" + Objects.toString(response.get("breakdown"), "Unavailable"));
                        status.setText("Calculation completed.");
                        calc.setDisable(false);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        status.setText("VTU calculation failed: " + ex.getMessage());
                        calc.setDisable(false);
                    });
                }
            }).start();
        });
        HBox selectors = new HBox(10, scheme, version);
        HBox subjectForm = new HBox(10, subCode, credits, marks, passed, add);
        box.getChildren().addAll(new Label("VTU SGPA Simulator"), selectors, status,
                new Label("Enter subjects"), subjectForm, subjects, remove, calc, result);
        VBox.setVgrow(subjects, Priority.ALWAYS);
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

    private void loadStudentWorkspace() {
        boolean canReadOwn = apiClient.hasAnyPermission("STUDENT_READ_OWN");
        boolean canReadLinked = apiClient.hasAnyPermission("PARENT_READ_LINKED");
        if (!canReadOwn && !canReadLinked) {
            loadDashboardView();
            return;
        }

        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        box.getChildren().add(new Label(canReadOwn ? "My Student Record" : "Linked Students"));

        if (canReadOwn) {
            Label ownStatus = new Label("Loading your student record...");
            TextArea ownRecord = new TextArea();
            ownRecord.setEditable(false);
            ownRecord.setPrefRowCount(8);
            box.getChildren().addAll(new Label("My record"), ownStatus, ownRecord);
            new Thread(() -> {
                try {
                    Map<String, Object> profile = DesktopApiClient.ownStudentDisplayRecord(apiClient.myStudentProfile());
                    Platform.runLater(() -> {
                        ownRecord.setText(formatStudentRecord(profile));
                        ownStatus.setText("Student record loaded from the backend.");
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> ownStatus.setText("Student record could not be loaded: " + ex.getMessage()));
                }
            }).start();
        }

        if (canReadLinked) {
            Label linkedStatus = new Label("Loading verified linked students...");
            TextField search = new TextField();
            search.setPromptText("Search linked students");
            TableView<Map<String, Object>> table = new TableView<>();
            table.getColumns().add(mapColumn("Student", "fullName"));
            table.getColumns().add(mapColumn("USN", "usn"));
            table.getColumns().add(mapColumn("Programme", "programmeCode"));
            table.getColumns().add(mapColumn("Department", "departmentCode"));
            table.getColumns().add(mapColumn("Semester", "currentSemester"));
            table.getColumns().add(mapColumn("Section", "currentSectionCode"));
            table.getColumns().add(mapColumn("Status", "studentStatus"));
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();
            FilteredList<Map<String, Object>> filteredRows = new FilteredList<>(rows, row -> true);
            table.setItems(filteredRows);
            search.textProperty().addListener((observable, oldValue, query) -> {
                String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
                filteredRows.setPredicate(row -> normalized.isEmpty() || row.values().stream()
                        .filter(Objects::nonNull)
                        .anyMatch(value -> value.toString().toLowerCase(java.util.Locale.ROOT).contains(normalized)));
            });
            box.getChildren().addAll(new Label("Verified linked students"), search, linkedStatus, table);
            VBox.setVgrow(table, Priority.ALWAYS);
            new Thread(() -> {
                try {
                    List<Map<String, Object>> linked = apiClient.linkedStudents().stream()
                            .map(DesktopApiClient::parentStudentDisplayRecord)
                            .toList();
                    Platform.runLater(() -> {
                        rows.setAll(linked);
                        linkedStatus.setText(linked.isEmpty() ? "No verified linked student records are available."
                                : linked.size() + " verified linked student(s)");
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> linkedStatus.setText(
                            "Linked student records could not be loaded: " + ex.getMessage()));
                }
            }).start();
        }

        mainShell.setCenter(box);
    }

    private static String formatStudentRecord(Map<String, Object> profile) {
        StringBuilder text = new StringBuilder();
        profile.forEach((field, value) -> text.append(switch (field) {
            case "fullName" -> "Name";
            case "admissionNumber" -> "Admission number";
            case "usn" -> "USN";
            case "departmentCode" -> "Department";
            case "programmeCode" -> "Programme";
            case "schemeCode" -> "Scheme";
            case "admissionYear" -> "Admission year";
            case "currentSemester" -> "Current semester";
            case "currentSectionCode" -> "Section";
            case "studentStatus" -> "Status";
            case "hostelResident" -> "Hostel resident";
            default -> field;
        }).append(": ").append(value == null ? "" : value).append("\n"));
        return text.toString();
    }

    private void loadMentorWorkspace() {
        if (!apiClient.hasAnyPermission("STUDENT_READ_MENTEES")) {
            loadDashboardView();
            return;
        }
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        box.getChildren().add(new Label("Mentor Dashboard"));
        Label status = new Label("Loading active mentees...");
        TextField search = new TextField();
        search.setPromptText("Search mentees");
        TableView<Map<String, Object>> table = new TableView<>();
        table.getColumns().add(mapColumn("Student", "studentName"));
        table.getColumns().add(mapColumn("USN", "studentUsn"));
        table.getColumns().add(mapColumn("Assignment", "assignmentType"));
        table.getColumns().add(mapColumn("Effective from", "effectiveFrom"));
        table.getColumns().add(mapColumn("Effective to", "effectiveTo"));
        table.getColumns().add(mapColumn("Status", "active"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();
        FilteredList<Map<String, Object>> filteredRows = new FilteredList<>(rows, row -> true);
        table.setItems(filteredRows);
        search.textProperty().addListener((observable, oldValue, query) -> {
            String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
            filteredRows.setPredicate(row -> normalized.isEmpty() || row.values().stream()
                    .filter(Objects::nonNull)
                    .anyMatch(value -> value.toString().toLowerCase(java.util.Locale.ROOT).contains(normalized)));
        });
        box.getChildren().addAll(status, search, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        mainShell.setCenter(box);
        new Thread(() -> {
            try {
                List<Map<String, Object>> mentees = apiClient.myMentees().stream()
                        .map(DesktopApiClient::mentorAssignmentDisplayRecord)
                        .toList();
                Platform.runLater(() -> {
                    rows.setAll(mentees);
                    status.setText("Active mentees: " + mentees.size());
                });
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("Mentee list could not be loaded: " + ex.getMessage()));
            }
        }).start();
    }

    private void loadNotificationsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Notifications");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        NotificationInboxController inbox = new NotificationInboxController();
        box.getChildren().addAll(title, inbox.controls(), inbox.statusLabel(), inbox.table(),
                inbox.pagination());
        VBox.setVgrow(inbox.table(), Priority.ALWAYS);
        mainShell.setCenter(box);
        inbox.loadPage(0);
    }

    private void loadAnnouncementsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Announcements");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        AnnouncementInboxController inbox = new AnnouncementInboxController();
        box.getChildren().addAll(title, inbox.filters(), inbox.statusLabel(), inbox.table(),
                inbox.actions(), inbox.pagination());
        VBox.setVgrow(inbox.table(), Priority.ALWAYS);
        mainShell.setCenter(box);
        inbox.loadPage(0);
    }

    private void loadSystemHealthView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("System Health");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        Label databaseStatus = new Label("Loading system health...");
        TableView<Map<String, Object>> migrations = new TableView<>();
        migrations.getColumns().add(mapColumn("Version", "version"));
        migrations.getColumns().add(mapColumn("Migration", "description"));
        migrations.getColumns().add(mapColumn("Installed", "installed_on"));
        migrations.getColumns().add(mapColumn("Successful", "success"));
        migrations.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        box.getChildren().addAll(title, databaseStatus, new Label("Recent database migrations"), migrations);
        VBox.setVgrow(migrations, Priority.ALWAYS);
        mainShell.setCenter(box);

        new Thread(() -> {
            try {
                Map<String, Object> health = apiClient.getSystemHealth();
                Object database = health.get("databaseStatus");
                if (!(database instanceof String)) {
                    throw new IllegalStateException("Backend returned an invalid database status");
                }
                List<Map<String, Object>> rows = DesktopApiClient.migrationRows(health);
                Platform.runLater(() -> {
                    databaseStatus.setText("Database: " + database);
                    migrations.setItems(FXCollections.observableArrayList(rows));
                });
            } catch (Exception ex) {
                Platform.runLater(() -> databaseStatus.setText("System health could not be loaded."));
            }
        }).start();
    }

    private void loadAuditLogsView() {
        if (!apiClient.hasAnyPermission("AUDIT_READ")) {
            loadDashboardView();
            return;
        }
        AuditLogController controller = new AuditLogController();
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Audit Logs");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");
        box.getChildren().addAll(title, controller.filters(), controller.statusLabel(),
                controller.table(), controller.pagination());
        VBox.setVgrow(controller.table(), Priority.ALWAYS);
        mainShell.setCenter(box);
        controller.loadPage(0);
    }

    private static TableColumn<Map<String, Object>, String> mapColumn(String title, String field) {
        TableColumn<Map<String, Object>, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                Objects.toString(cell.getValue().get(field), "")));
        return column;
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

    private final class AuditLogController {

        private final TextField search = new TextField();
        private final TableView<Map<String, Object>> table = new TableView<>();
        private final Label status = new Label();
        private final Label pageStatus = new Label();
        private final ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();
        private final FilteredList<Map<String, Object>> filteredRows = new FilteredList<>(rows, row -> true);
        private final Button previous = new Button("Previous");
        private final Button next = new Button("Next");
        private int page;
        private int totalPages;

        private AuditLogController() {
            search.setPromptText("Filter current page");
            search.textProperty().addListener((observable, oldValue, query) -> applyFilter(query));
            table.setItems(filteredRows);
            table.getColumns().add(mapColumn("Occurred", "occurredAt"));
            table.getColumns().add(mapColumn("Actor", "actorUsername"));
            table.getColumns().add(mapColumn("Action", "actionType"));
            table.getColumns().add(mapColumn("Record type", "entityType"));
            table.getColumns().add(mapColumn("Outcome", "approvalStatus"));
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            previous.setOnAction(event -> loadPage(page - 1));
            next.setOnAction(event -> loadPage(page + 1));
        }

        private HBox filters() {
            Button refresh = new Button("Refresh");
            refresh.setOnAction(event -> loadPage(page));
            return new HBox(10, search, refresh);
        }

        private Label statusLabel() { return status; }
        private TableView<Map<String, Object>> table() { return table; }
        private HBox pagination() { return new HBox(10, previous, pageStatus, next); }

        private void loadPage(int requestedPage) {
            page = requestedPage;
            int requested = requestedPage;
            status.setText("Loading audit records...");
            updatePager();
            new Thread(() -> {
                try {
                    DesktopApiClient.AuditPage result = apiClient.auditLogs(requested);
                    Platform.runLater(() -> {
                        if (page != requested) {
                            return;
                        }
                        totalPages = result.totalPages();
                        if (totalPages > 0 && page >= totalPages) {
                            loadPage(totalPages - 1);
                            return;
                        }
                        rows.setAll(result.records());
                        status.setText(result.totalElements() + " audit record(s)");
                        applyFilter(search.getText());
                        updatePager();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        if (page != requested) {
                            return;
                        }
                        rows.clear();
                        totalPages = 0;
                        status.setText("Audit records could not be loaded: " + ex.getMessage());
                        updatePager();
                    });
                }
            }).start();
        }

        private void applyFilter(String query) {
            String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
            filteredRows.setPredicate(row -> normalized.isEmpty()
                    || List.of("occurredAt", "actorUsername", "actionType", "entityType", "approvalStatus").stream()
                    .map(row::get)
                    .filter(Objects::nonNull)
                    .anyMatch(value -> value.toString().toLowerCase(java.util.Locale.ROOT).contains(normalized)));
        }

        private void updatePager() {
            previous.setDisable(totalPages == 0 || page <= 0);
            next.setDisable(totalPages == 0 || page + 1 >= totalPages);
            pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
        }
    }

    private final class AnnouncementInboxController {

        private final TextField search = new TextField();
        private final TableView<Map<String, Object>> table = new TableView<>();
        private final Label status = new Label();
        private final Label pageStatus = new Label();
        private final ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();
        private final FilteredList<Map<String, Object>> filteredRows = new FilteredList<>(rows, row -> true);
        private final Button previous = new Button("Previous");
        private final Button next = new Button("Next");
        private final Button markRead = new Button("Mark selected as read");
        private int page;
        private int totalPages;

        private AnnouncementInboxController() {
            search.setPromptText("Search announcements");
            search.textProperty().addListener((observable, oldValue, query) -> applyFilter(query));
            table.setItems(filteredRows);
            table.getColumns().add(mapColumn("Published", "publishAt"));
            table.getColumns().add(mapColumn("Title", "title"));
            table.getColumns().add(mapColumn("Category", "category"));
            table.getColumns().add(mapColumn("Priority", "priority"));
            table.getColumns().add(mapColumn("Message", "message"));
            table.getColumns().add(mapColumn("Read", "readAt"));
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            previous.setOnAction(event -> loadPage(page - 1));
            next.setOnAction(event -> loadPage(page + 1));
            markRead.setOnAction(event -> markSelected());
            table.getSelectionModel().selectedItemProperty().addListener(
                    (observable, oldValue, selected) -> updateAction(selected));
            updateAction(null);
        }

        private HBox filters() {
            Button refresh = new Button("Refresh");
            refresh.setOnAction(event -> loadPage(page));
            return new HBox(10, search, refresh);
        }

        private Label statusLabel() { return status; }
        private TableView<Map<String, Object>> table() { return table; }
        private HBox actions() { return new HBox(10, markRead); }
        private HBox pagination() { return new HBox(10, previous, pageStatus, next); }

        private void loadPage(int requestedPage) {
            page = requestedPage;
            int requested = requestedPage;
            status.setText("Loading announcements...");
            updatePager();
            new Thread(() -> {
                try {
                    DesktopApiClient.AnnouncementPage result = apiClient.myAnnouncements(requested, 20);
                    Platform.runLater(() -> {
                        if (page != requested) {
                            return;
                        }
                        totalPages = result.totalPages();
                        if (totalPages > 0 && page >= totalPages) {
                            loadPage(totalPages - 1);
                            return;
                        }
                        rows.setAll(result.announcements());
                        status.setText(result.totalElements() + " announcement(s)");
                        applyFilter(search.getText());
                        updatePager();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        if (page != requested) {
                            return;
                        }
                        rows.clear();
                        status.setText("Announcements could not be loaded: " + ex.getMessage());
                        totalPages = 0;
                        updatePager();
                    });
                }
            }).start();
        }

        private void applyFilter(String query) {
            String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
            filteredRows.setPredicate(row -> normalized.isEmpty()
                    || List.of("title", "message", "category", "priority").stream()
                    .map(row::get)
                    .filter(Objects::nonNull)
                    .anyMatch(value -> value.toString().toLowerCase(java.util.Locale.ROOT).contains(normalized)));
        }

        private void updateAction(Map<String, Object> selected) {
            boolean needsAcknowledgement = selected != null
                    && Boolean.TRUE.equals(selected.get("acknowledgementRequired"))
                    && selected.get("acknowledgedAt") == null;
            boolean alreadyComplete = selected != null && selected.get("readAt") != null && !needsAcknowledgement;
            markRead.setText(needsAcknowledgement ? "Acknowledge selected"
                    : "Mark selected as read");
            markRead.setDisable(selected == null || alreadyComplete);
        }

        private void markSelected() {
            Map<String, Object> selected = table.getSelectionModel().getSelectedItem();
            if (selected == null || !(selected.get("id") instanceof Number id)) {
                status.setText("Select a valid announcement first.");
                return;
            }
            boolean acknowledge = Boolean.TRUE.equals(selected.get("acknowledgementRequired"))
                    && selected.get("acknowledgedAt") == null;
            markRead.setDisable(true);
            new Thread(() -> {
                try {
                    apiClient.markAnnouncementRead(id.longValue(), acknowledge);
                    Platform.runLater(() -> {
                        status.setText(acknowledge ? "Announcement acknowledged." : "Announcement marked as read.");
                        loadPage(page);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        status.setText("Announcement status could not be updated: " + ex.getMessage());
                        updateAction(selected);
                    });
                }
            }).start();
        }

        private void updatePager() {
            previous.setDisable(totalPages == 0 || page <= 0);
            next.setDisable(totalPages == 0 || page + 1 >= totalPages);
            pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
        }
    }

    private final class NotificationInboxController {

        private final TextField search = new TextField();
        private final CheckBox unreadOnly = new CheckBox("Unread only");
        private final TableView<Map<String, Object>> table = new TableView<>();
        private final Label status = new Label();
        private final Label pageStatus = new Label();
        private final Button previous = new Button("Previous");
        private final Button next = new Button("Next");
        private final Button markRead = new Button("Mark selected read");
        private int page;
        private int totalPages;
        private int requestSequence;
        private List<Map<String, Object>> currentPage = List.of();

        private NotificationInboxController() {
            search.setPromptText("Search title, message, or channel");
            search.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
            unreadOnly.selectedProperty().addListener((observable, oldValue, selected) -> loadPage(0));

            table.getColumns().add(textColumn("Received", "createdAt"));
            table.getColumns().add(textColumn("Title", "title"));
            table.getColumns().add(textColumn("Message", "body"));
            table.getColumns().add(textColumn("Channel", "channel"));
            table.getColumns().add(textColumn("Read", "read"));
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

            previous.setOnAction(event -> loadPage(page - 1));
            next.setOnAction(event -> loadPage(page + 1));
            markRead.setDisable(true);
            markRead.setOnAction(event -> markSelectedRead());
            table.getSelectionModel().selectedItemProperty().addListener((observable, oldRow, selected) ->
                    markRead.setDisable(selected == null || Boolean.TRUE.equals(selected.get("read"))));
        }

        private HBox controls() {
            HBox controls = new HBox(10, search, unreadOnly, markRead);
            controls.setAlignment(Pos.CENTER_LEFT);
            return controls;
        }

        private TableView<Map<String, Object>> table() {
            return table;
        }

        private Label statusLabel() {
            return status;
        }

        private HBox pagination() {
            return new HBox(10, previous, pageStatus, next);
        }

        private void loadPage(int requestedPage) {
            if (requestedPage < 0) {
                return;
            }
            page = requestedPage;
            boolean unreadFilter = unreadOnly.isSelected();
            int requestId = ++requestSequence;
            status.setText("Loading notifications...");
            previous.setDisable(true);
            next.setDisable(true);
            new Thread(() -> {
                try {
                    DesktopApiClient.NotificationPage result = apiClient.myNotifications(requestedPage, unreadFilter);
                    List<Map<String, Object>> displayRows = result.notifications().stream()
                            .map(NotificationInboxController::displayRecord)
                            .toList();
                    Platform.runLater(() -> {
                        if (requestId != requestSequence) {
                            return;
                        }
                        totalPages = result.totalPages();
                        if (totalPages > 0 && page >= totalPages) {
                            loadPage(totalPages - 1);
                            return;
                        }
                        currentPage = displayRows;
                        status.setText(currentPage.isEmpty() ? "No notifications found."
                                : result.totalElements() + " notification(s)");
                        applyFilter();
                        updatePagination();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        if (requestId != requestSequence) {
                            return;
                        }
                        currentPage = List.of();
                        table.setItems(FXCollections.observableArrayList());
                        totalPages = 0;
                        status.setText("Notifications could not be loaded.");
                        updatePagination();
                    });
                }
            }).start();
        }

        private void applyFilter() {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            table.setItems(FXCollections.observableArrayList(currentPage.stream()
                    .filter(row -> query.isEmpty()
                            || contains(row.get("title"), query)
                            || contains(row.get("body"), query)
                            || contains(row.get("channel"), query))
                    .toList()));
            Map<String, Object> selected = table.getSelectionModel().getSelectedItem();
            markRead.setDisable(selected == null || Boolean.TRUE.equals(selected.get("read")));
        }

        private void markSelectedRead() {
            Map<String, Object> selected = table.getSelectionModel().getSelectedItem();
            if (selected == null || !(selected.get("id") instanceof Number id)) {
                status.setText("Select an unread notification first.");
                return;
            }
            markRead.setDisable(true);
            new Thread(() -> {
                try {
                    apiClient.markNotificationRead(id.longValue());
                    Platform.runLater(() -> {
                        status.setText("Notification marked as read.");
                        if (unreadOnly.isSelected()) {
                            loadPage(page);
                        } else {
                            selected.put("read", true);
                            applyFilter();
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        status.setText("Notification could not be marked as read.");
                        markRead.setDisable(false);
                    });
                }
            }).start();
        }

        private void updatePagination() {
            previous.setDisable(totalPages == 0 || page == 0);
            next.setDisable(totalPages == 0 || page + 1 >= totalPages);
            pageStatus.setText(totalPages == 0 ? "No pages" : "Page " + (page + 1) + " of " + totalPages);
        }

        private static Map<String, Object> displayRecord(Map<String, Object> notification) {
            Object id = notification.get("id");
            if (!(id instanceof Number)) {
                throw new IllegalStateException("Backend returned a notification without a valid identifier");
            }
            Map<String, Object> displayRecord = new java.util.LinkedHashMap<>();
            displayRecord.put("id", id);
            displayRecord.put("title", Objects.toString(notification.get("title"), ""));
            displayRecord.put("body", Objects.toString(notification.get("body"), ""));
            displayRecord.put("channel", Objects.toString(notification.get("channel"), ""));
            displayRecord.put("createdAt", Objects.toString(notification.get("createdAt"), ""));
            displayRecord.put("read", Boolean.TRUE.equals(notification.get("read")));
            return displayRecord;
        }

        private static boolean contains(Object value, String query) {
            return value != null && value.toString().toLowerCase(java.util.Locale.ROOT).contains(query);
        }

        private static TableColumn<Map<String, Object>, String> textColumn(String title, String field) {
            TableColumn<Map<String, Object>, String> column = new TableColumn<>(title);
            column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    Objects.toString(cell.getValue().get(field), "")));
            return column;
        }
    }

    private void showChangePasswordDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.setHeaderText("Update your KVG CAMPUS 360 password");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));
        PasswordField currentField = new PasswordField();
        PasswordField newField = new PasswordField();
        PasswordField confirmField = new PasswordField();
        grid.addRow(0, new Label("Current Password:"), currentField);
        grid.addRow(1, new Label("New Password:"), newField);
        grid.addRow(2, new Label("Confirm Password:"), confirmField);
        dialog.getDialogPane().setContent(grid);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!newField.getText().equals(confirmField.getText())) {
                new Alert(Alert.AlertType.ERROR, "New passwords do not match.").showAndWait();
                event.consume();
                return;
            }
            try {
                apiClient.changePassword(currentField.getText(), newField.getText());
                new Alert(Alert.AlertType.INFORMATION, "Password updated successfully.").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Failed: " + ex.getMessage()).showAndWait();
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private void loadStaffStudentsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Staff & Student Directory");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Staff tab
        VBox staffPane = new VBox(8);
        staffPane.setPadding(new Insets(10));
        TextField staffCollege = new TextField("1");
        staffCollege.setPrefWidth(70);
        TextField staffQuery = new TextField();
        staffQuery.setPromptText("Search staff by name or employee code");
        Button staffSearchBtn = new Button("Search Staff");
        Label staffStatus = new Label("Ready");
        TableView<Map<String, Object>> staffTable = mapTable(
                List.of("ID", "Emp Code", "Name", "Designation", "Department", "Status"),
                List.of("id", "employeeCode", "fullName", "designationName", "departmentCode", "employmentStatus"));
        staffSearchBtn.setOnAction(e -> runTableTask(staffStatus, staffTable, () -> {
            Map<String, Object> page = apiClient.listStaff(Long.parseLong(staffCollege.getText().trim()), staffQuery.getText(), 0, 50);
            Object content = page.get("content");
            return content instanceof List<?> list ? castMapList(list) : List.of();
        }));
        staffPane.getChildren().addAll(new HBox(8, new Label("College ID:"), staffCollege, staffQuery, staffSearchBtn), staffStatus, staffTable);

        // Student tab
        VBox studentPane = new VBox(8);
        studentPane.setPadding(new Insets(10));
        TextField studentCollege = new TextField("1");
        studentCollege.setPrefWidth(70);
        TextField studentQuery = new TextField();
        studentQuery.setPromptText("Search student by USN or name");
        Button studentSearchBtn = new Button("Search Students");
        Label studentStatus = new Label("Ready");
        TableView<Map<String, Object>> studentTable = mapTable(
                List.of("ID", "USN", "Name", "Department", "Semester", "Status"),
                List.of("id", "usn", "fullName", "departmentCode", "currentSemester", "academicStatus"));
        studentSearchBtn.setOnAction(e -> runTableTask(studentStatus, studentTable, () -> {
            Map<String, Object> page = apiClient.listStudents(Long.parseLong(studentCollege.getText().trim()), studentQuery.getText(), 0, 50);
            Object content = page.get("content");
            return content instanceof List<?> list ? castMapList(list) : List.of();
        }));
        studentPane.getChildren().addAll(new HBox(8, new Label("College ID:"), studentCollege, studentQuery, studentSearchBtn), studentStatus, studentTable);

        tabs.getTabs().addAll(new Tab("Staff Directory", staffPane), new Tab("Student Directory", studentPane));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        box.getChildren().addAll(title, tabs);
        mainShell.setCenter(box);
    }

    private void loadAcademicOpsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Attendance & Assessment Operations");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Attendance tab
        GridPane attForm = new GridPane();
        attForm.setHgap(10);
        attForm.setVgap(8);
        attForm.setPadding(new Insets(12));
        TextField offeringId = new TextField("1");
        TextField sessionDate = new TextField(java.time.LocalDate.now().toString());
        TextField presentIds = new TextField();
        presentIds.setPromptText("Comma-separated student IDs (e.g. 1,2,3)");
        TextField absentIds = new TextField();
        absentIds.setPromptText("Comma-separated absent student IDs");
        TextField topicField = new TextField();
        topicField.setPromptText("Topic covered");
        Label attStatus = new Label("Enter session details to mark attendance.");
        Button markBtn = new Button("Submit Attendance");
        markBtn.setOnAction(e -> {
            attStatus.setText("Submitting attendance...");
            new Thread(() -> {
                try {
                    Map<String, Object> payload = new java.util.LinkedHashMap<>();
                    payload.put("subjectOfferingId", Long.parseLong(offeringId.getText().trim()));
                    payload.put("sessionDate", sessionDate.getText().trim());
                    payload.put("topicCovered", topicField.getText().trim());
                    payload.put("presentStudentIds", parseLongList(presentIds.getText()));
                    payload.put("absentStudentIds", parseLongList(absentIds.getText()));
                    Map<String, Object> res = apiClient.markSessionAttendance(payload);
                    Platform.runLater(() -> attStatus.setText("Attendance saved: session " + res.get("id")));
                } catch (Exception ex) {
                    Platform.runLater(() -> attStatus.setText("Error: " + ex.getMessage()));
                }
            }).start();
        });
        attForm.addRow(0, new Label("Subject Offering ID:"), offeringId);
        attForm.addRow(1, new Label("Session Date (YYYY-MM-DD):"), sessionDate);
        attForm.addRow(2, new Label("Topic Covered:"), topicField);
        attForm.addRow(3, new Label("Present Student IDs:"), presentIds);
        attForm.addRow(4, new Label("Absent Student IDs:"), absentIds);
        attForm.addRow(5, markBtn, attStatus);

        // Assessments tab
        VBox assessPane = new VBox(8);
        assessPane.setPadding(new Insets(10));
        TextField sectionId = new TextField("1");
        sectionId.setPrefWidth(70);
        TextField semesterId = new TextField("1");
        semesterId.setPrefWidth(70);
        Button loadAssessBtn = new Button("Load Assessments");
        Button lockAssessBtn = new Button("Lock Selected");
        Label assessStatus = new Label("Ready");
        TableView<Map<String, Object>> assessTable = mapTable(
                List.of("ID", "Title", "Type", "Max Marks", "Status"),
                List.of("id", "title", "assessmentType", "maxMarks", "lockStatus"));
        loadAssessBtn.setOnAction(e -> runTableTask(assessStatus, assessTable,
                () -> apiClient.listAssessments(Long.parseLong(sectionId.getText().trim()), Long.parseLong(semesterId.getText().trim()))));
        lockAssessBtn.setOnAction(e -> {
            Map<String, Object> selected = assessTable.getSelectionModel().getSelectedItem();
            if (selected == null || !(selected.get("id") instanceof Number id)) {
                assessStatus.setText("Select an assessment row first.");
                return;
            }
            assessStatus.setText("Locking assessment...");
            new Thread(() -> {
                try {
                    apiClient.lockAssessment(id.longValue());
                    Platform.runLater(() -> {
                        assessStatus.setText("Assessment " + id + " locked.");
                        loadAssessBtn.fire();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> assessStatus.setText("Error: " + ex.getMessage()));
                }
            }).start();
        });
        assessPane.getChildren().addAll(new HBox(8, new Label("Section ID:"), sectionId, new Label("Semester ID:"), semesterId, loadAssessBtn, lockAssessBtn), assessStatus, assessTable);

        tabs.getTabs().addAll(new Tab("Mark Attendance", attForm), new Tab("Assessments & Lock", assessPane));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        box.getChildren().addAll(title, tabs);
        mainShell.setCenter(box);
    }

    private void loadCampusServicesView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));
        Label title = new Label("Timetable, Examinations, Finance & Library");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f2d5c;");

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Timetable tab
        VBox ttPane = new VBox(8);
        ttPane.setPadding(new Insets(10));
        TextField ttSection = new TextField("1");
        ttSection.setPrefWidth(70);
        Button ttBtn = new Button("Load Timetable");
        Label ttStatus = new Label("Ready");
        TableView<Map<String, Object>> ttTable = mapTable(
                List.of("Day", "Slot", "Start", "End", "Subject", "Room"),
                List.of("dayOfWeek", "slotOrder", "startTime", "endTime", "subjectCode", "roomCode"));
        ttBtn.setOnAction(e -> runTableTask(ttStatus, ttTable, () -> apiClient.getSectionTimetable(Long.parseLong(ttSection.getText().trim()))));
        ttPane.getChildren().addAll(new HBox(8, new Label("Section ID:"), ttSection, ttBtn), ttStatus, ttTable);

        // Exams tab
        VBox examPane = new VBox(8);
        examPane.setPadding(new Insets(10));
        TextField examCollege = new TextField("1");
        examCollege.setPrefWidth(70);
        TextField hallStudentId = new TextField();
        hallStudentId.setPromptText("Student ID for hall ticket");
        Button examBtn = new Button("Load Exam Sessions");
        Button hallTicketBtn = new Button("Issue Hall Ticket");
        Label examStatus = new Label("Ready");
        TableView<Map<String, Object>> examTable = mapTable(
                List.of("ID", "Name", "Type", "Start", "End", "Status"),
                List.of("id", "name", "examType", "startDate", "endDate", "status"));
        examBtn.setOnAction(e -> runTableTask(examStatus, examTable, () -> apiClient.listExamSessions(Long.parseLong(examCollege.getText().trim()))));
        hallTicketBtn.setOnAction(e -> {
            Map<String, Object> selected = examTable.getSelectionModel().getSelectedItem();
            if (selected == null || !(selected.get("id") instanceof Number sessionId)) {
                examStatus.setText("Select an exam session first.");
                return;
            }
            new Thread(() -> {
                try {
                    Map<String, Object> ticket = apiClient.issueHallTicket(sessionId.longValue(), Long.parseLong(hallStudentId.getText().trim()));
                    Platform.runLater(() -> examStatus.setText("Hall ticket issued: " + ticket.get("ticketNumber")));
                } catch (Exception ex) {
                    Platform.runLater(() -> examStatus.setText("Error: " + ex.getMessage()));
                }
            }).start();
        });
        examPane.getChildren().addAll(new HBox(8, new Label("College ID:"), examCollege, examBtn, hallStudentId, hallTicketBtn), examStatus, examTable);

        // Finance tab
        VBox finPane = new VBox(8);
        finPane.setPadding(new Insets(10));
        TextField finStudent = new TextField("1");
        finStudent.setPrefWidth(70);
        Button finBtn = new Button("Load Invoices");
        TextField payAmount = new TextField();
        payAmount.setPromptText("Amount");
        payAmount.setPrefWidth(90);
        TextField payRef = new TextField();
        payRef.setPromptText("Reference / Receipt");
        Button payBtn = new Button("Record Payment");
        Label finStatus = new Label("Ready");
        TableView<Map<String, Object>> finTable = mapTable(
                List.of("ID", "Invoice No", "Total", "Paid", "Due", "Status"),
                List.of("id", "invoiceNumber", "totalAmount", "paidAmount", "dueDate", "status"));
        finBtn.setOnAction(e -> runTableTask(finStatus, finTable, () -> apiClient.getStudentInvoices(Long.parseLong(finStudent.getText().trim()))));
        payBtn.setOnAction(e -> {
            Map<String, Object> selected = finTable.getSelectionModel().getSelectedItem();
            if (selected == null || !(selected.get("id") instanceof Number invoiceId)) {
                finStatus.setText("Select an invoice row first.");
                return;
            }
            new Thread(() -> {
                try {
                    Map<String, Object> payment = apiClient.recordPayment(Map.of(
                            "invoiceId", invoiceId.longValue(),
                            "amount", new java.math.BigDecimal(payAmount.getText().trim()),
                            "paymentMode", "ONLINE",
                            "transactionReference", payRef.getText().trim()));
                    Platform.runLater(() -> {
                        finStatus.setText("Payment recorded: " + payment.get("receiptNumber"));
                        finBtn.fire();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> finStatus.setText("Error: " + ex.getMessage()));
                }
            }).start();
        });
        finPane.getChildren().addAll(new HBox(8, new Label("Student ID:"), finStudent, finBtn, payAmount, payRef, payBtn), finStatus, finTable);

        // Library tab
        VBox libPane = new VBox(8);
        libPane.setPadding(new Insets(10));
        TextField libCollege = new TextField("1");
        libCollege.setPrefWidth(60);
        TextField libQuery = new TextField();
        libQuery.setPromptText("Search books by title/ISBN/author");
        Button searchBooksBtn = new Button("Search Catalogue");
        Button myIssuesBtn = new Button("My Library Issues");
        Label libStatus = new Label("Ready");
        TableView<Map<String, Object>> libTable = mapTable(
                List.of("ID", "Title", "Author/ISBN", "Status/Available", "Due Date"),
                List.of("id", "title", "author", "availableCopies", "dueDate"));
        searchBooksBtn.setOnAction(e -> runTableTask(libStatus, libTable, () -> apiClient.listBooks(Long.parseLong(libCollege.getText().trim()), libQuery.getText())));
        myIssuesBtn.setOnAction(e -> runTableTask(libStatus, libTable, apiClient::myLibraryIssues));
        libPane.getChildren().addAll(new HBox(8, new Label("College ID:"), libCollege, libQuery, searchBooksBtn, myIssuesBtn), libStatus, libTable);

        tabs.getTabs().addAll(
                new Tab("Timetable", ttPane),
                new Tab("Examinations", examPane),
                new Tab("Finance", finPane),
                new Tab("Library", libPane));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        box.getChildren().addAll(title, tabs);
        mainShell.setCenter(box);
    }

    private TableView<Map<String, Object>> mapTable(List<String> headers, List<String> fields) {
        TableView<Map<String, Object>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        for (int i = 0; i < headers.size(); i++) {
            String field = fields.get(i);
            TableColumn<Map<String, Object>, String> col = new TableColumn<>(headers.get(i));
            col.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Objects.toString(cell.getValue().get(field), "")));
            table.getColumns().add(col);
        }
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    private void runTableTask(Label status, TableView<Map<String, Object>> table,
                              java.util.concurrent.Callable<List<Map<String, Object>>> task) {
        status.setText("Loading...");
        new Thread(() -> {
            try {
                List<Map<String, Object>> rows = task.call();
                Platform.runLater(() -> {
                    table.setItems(FXCollections.observableArrayList(rows));
                    status.setText(rows.size() + " record(s) loaded.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("Error: " + ex.getMessage()));
            }
        }).start();
    }

    private static List<Long> parseLongList(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        List<Long> ids = new java.util.ArrayList<>();
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                ids.add(Long.parseLong(trimmed));
            }
        }
        return ids;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> castMapList(List<?> list) {
        List<Map<String, Object>> rows = new java.util.ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                rows.add((Map<String, Object>) map);
            }
        }
        return rows;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
