package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Route(value = "exam-finance", layout = MainLayout.class)
@PageTitle("Examinations & Finance | KVG CAMPUS 360")
public class ExamFinanceView extends VerticalLayout {

    private final BackendApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();
    private Long defaultCollegeId = 1L;

    public ExamFinanceView(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setSizeFull();
        setPadding(true);
        add(new H2("Examination Centre & Accounts / Finance"));

        if (!apiClient.isAuthenticated()) {
            return;
        }
        try {
            List<Map<String, Object>> colleges = apiClient.listColleges();
            if (!colleges.isEmpty() && colleges.get(0).get("id") instanceof Number n) {
                defaultCollegeId = n.longValue();
            }
        } catch (Exception ignored) {}

        Tab examTab = new Tab("Examinations & Hall Tickets");
        Tab finTab = new Tab("Invoices & Fee Payments");
        Tabs tabs = new Tabs(examTab, finTab);
        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == examTab) showExams();
            else showFinance();
        });

        content.setSizeFull();
        content.setPadding(false);
        add(tabs, content);
        showExams();
    }

    private void showExams() {
        content.removeAll();
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("title")).setHeader("Session").setFlexGrow(1);
        grid.addColumn(m -> m.get("examType")).setHeader("Type").setAutoWidth(true);
        grid.addColumn(m -> m.get("startDate")).setHeader("Start").setAutoWidth(true);
        grid.addColumn(m -> m.get("status")).setHeader("Status").setAutoWidth(true);

        Runnable load = () -> {
            try {
                grid.setItems(apiClient.listExamSessions(defaultCollegeId));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };

        if (apiClient.hasAnyPermission("EXAM_MANAGE")) {
            IntegerField ayId = new IntegerField("Academic Year ID");
            TextField title = new TextField("Session Title");
            ComboBox<String> type = new ComboBox<>("Exam Type");
            type.setItems("INTERNAL", "VTU_REGULAR", "VTU_SUPPLEMENTARY", "ODE");
            type.setValue("VTU_REGULAR");
            DatePicker start = new DatePicker("Start Date", LocalDate.now());
            DatePicker end = new DatePicker("End Date", LocalDate.now().plusDays(14));
            Button createBtn = new Button("Create Session", ev -> {
                try {
                    apiClient.createExamSession(Map.of(
                            "collegeId", defaultCollegeId,
                            "academicYearId", ayId.getValue().longValue(),
                            "title", title.getValue().trim(),
                            "examType", type.getValue(),
                            "startDate", start.getValue().toString(),
                            "endDate", end.getValue().toString()));
                    load.run();
                    Notification.show("Exam session created.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
                }
            });
            createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            IntegerField htSessId = new IntegerField("Session ID");
            IntegerField htStuId = new IntegerField("Student ID");
            Button htBtn = new Button("Issue Hall Ticket", ev -> {
                try {
                    Map<String, Object> ht = apiClient.issueHallTicket(
                            htSessId.getValue().longValue(), htStuId.getValue().longValue());
                    Notification.show("Issued: " + ht.get("ticketNumber"), 3500, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
                }
            });

            content.add(
                    new HorizontalLayout(ayId, title, type, start, end, createBtn),
                    new HorizontalLayout(htSessId, htStuId, htBtn));
        }

        content.add(grid);
        load.run();
    }

    private void showFinance() {
        content.removeAll();
        IntegerField studentId = new IntegerField("Student ID");
        Grid<Map<String, Object>> grid = new Grid<>();
        grid.addColumn(m -> m.get("id")).setHeader("ID").setAutoWidth(true);
        grid.addColumn(m -> m.get("invoiceNumber")).setHeader("Invoice #").setAutoWidth(true);
        grid.addColumn(m -> m.get("totalAmount")).setHeader("Total").setAutoWidth(true);
        grid.addColumn(m -> m.get("paidAmount")).setHeader("Paid").setAutoWidth(true);
        grid.addColumn(m -> m.get("balanceDue")).setHeader("Balance").setAutoWidth(true);
        grid.addColumn(m -> m.get("status")).setHeader("Status").setAutoWidth(true);

        Button loadBtn = new Button("Load Invoices", ev -> {
            try {
                grid.setItems(apiClient.getStudentInvoices(studentId.getValue().longValue()));
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        content.add(new HorizontalLayout(studentId, loadBtn));

        if (apiClient.hasAnyPermission("FINANCE_MANAGE")) {
            IntegerField ayId = new IntegerField("Academic Year ID");
            NumberField total = new NumberField("Invoice Amount");
            Button invBtn = new Button("Generate Invoice", ev -> {
                try {
                    apiClient.createInvoice(Map.of(
                            "studentId", studentId.getValue().longValue(),
                            "academicYearId", ayId.getValue().longValue(),
                            "totalAmount", total.getValue()));
                    grid.setItems(apiClient.getStudentInvoices(studentId.getValue().longValue()));
                    Notification.show("Invoice generated.", 3000, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
                }
            });
            invBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            IntegerField invId = new IntegerField("Invoice ID");
            NumberField payAmt = new NumberField("Payment Amount");
            ComboBox<String> method = new ComboBox<>("Method");
            method.setItems("UPI", "CASH", "CARD", "NET_BANKING", "DD", "CHALLAN");
            method.setValue("UPI");
            Button payBtn = new Button("Record Payment", ev -> {
                try {
                    Map<String, Object> p = apiClient.recordPayment(Map.of(
                            "invoiceId", invId.getValue().longValue(),
                            "amount", payAmt.getValue(),
                            "paymentMethod", method.getValue()));
                    grid.setItems(apiClient.getStudentInvoices(studentId.getValue().longValue()));
                    Notification.show("Receipt: " + p.get("receiptNumber"), 3500, Notification.Position.TOP_CENTER);
                } catch (Exception ex) {
                    Notification.show("Error: " + ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
                }
            });
            content.add(
                    new HorizontalLayout(ayId, total, invBtn),
                    new HorizontalLayout(invId, payAmt, method, payBtn));
        }

        content.add(grid);
    }
}
