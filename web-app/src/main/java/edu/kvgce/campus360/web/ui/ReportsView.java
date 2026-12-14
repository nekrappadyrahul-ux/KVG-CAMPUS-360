package edu.kvgce.campus360.web.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import edu.kvgce.campus360.web.client.BackendApiClient;
import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Route(value = "reports", layout = MainLayout.class)
@PageTitle("Report Cards & WhatsApp Delivery | KVG CAMPUS 360")
public class ReportsView extends VerticalLayout {

    public ReportsView(BackendApiClient apiClient) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        add(new H2("Student Report Cards & WhatsApp Delivery"));

        IntegerField studentId = new IntegerField("Student ID");
        studentId.setValue(1);
        IntegerField academicYearId = new IntegerField("Academic Year ID");
        academicYearId.setValue(1);
        IntegerField semesterId = new IntegerField("Semester ID");
        semesterId.setValue(1);
        ComboBox<String> reportType = new ComboBox<>("Report Type",
                "IA_1", "IA_2", "SEMESTER_EXAM", "ATTENDANCE",
                "ACADEMIC_PROGRESS", "CONSOLIDATED", "BACKLOG", "PARENT_PROGRESS");
        reportType.setValue("ACADEMIC_PROGRESS");
        TextField remarks = new TextField("Mentor Remarks");
        remarks.setWidthFull();

        IntegerField documentIdField = new IntegerField("Report Document ID");
        Span generatedInfo = new Span();
        Anchor pdfLink = new Anchor();
        pdfLink.setTarget("_blank");
        pdfLink.setText("Download Report PDF");
        pdfLink.setVisible(false);

        Button generateBtn = new Button("Generate Report Card", e -> {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("studentId", studentId.getValue().longValue());
                payload.put("academicYearId", academicYearId.getValue().longValue());
                payload.put("semesterId", semesterId.getValue().longValue());
                payload.put("reportType", reportType.getValue());
                payload.put("mentorRemarks", remarks.getValue());
                Map<String, Object> res = apiClient.generateReportCard(payload);
                Number docId = (Number) res.get("documentId");
                if (docId != null) {
                    documentIdField.setValue(docId.intValue());
                    String fileName = Objects.toString(res.get("fileName"), "report-card.pdf");
                    StreamResource resource = new StreamResource(fileName,
                            () -> new ByteArrayInputStream(apiClient.downloadReportPdf(docId.longValue())));
                    pdfLink.setHref(resource);
                    pdfLink.setVisible(true);
                }
                generatedInfo.setText("Generated Version " + res.get("versionNumber")
                        + " · Doc ID: " + res.get("documentId")
                        + " · File: " + res.get("fileName"));
                Notification.show("Report card generated.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("Generation failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });

        add(new H3("1. Generate Versioned PDF Report Card"),
                new HorizontalLayout(studentId, academicYearId, semesterId, reportType),
                remarks,
                new HorizontalLayout(generateBtn, generatedInfo, pdfLink));

        Checkbox sendToStudent = new Checkbox("Send to Student", true);
        Checkbox sendToParents = new Checkbox("Send to Linked Parents", true);
        IntegerField expiryHours = new IntegerField("Link Expiry (Hours)");
        expiryHours.setValue(48);

        Grid<Map<String, Object>> outcomeGrid = new Grid<>();
        outcomeGrid.addColumn(r -> Objects.toString(r.get("recipientRole"), "")).setHeader("Role").setAutoWidth(true);
        outcomeGrid.addColumn(r -> Objects.toString(r.get("recipientName"), "")).setHeader("Recipient").setAutoWidth(true);
        outcomeGrid.addColumn(r -> Objects.toString(r.get("channel"), "")).setHeader("Channel").setAutoWidth(true);
        outcomeGrid.addColumn(r -> Objects.toString(r.get("deliveryStatus"), "")).setHeader("Status").setAutoWidth(true);
        outcomeGrid.addColumn(r -> Objects.toString(r.get("whatsappClickToChatUrl"), "")).setHeader("Click-to-Chat / Link").setFlexGrow(1);
        outcomeGrid.setWidthFull();

        Button shareBtn = new Button("Share via WhatsApp", e -> {
            if (documentIdField.getValue() == null) {
                Notification.show("Enter or generate a Report Document ID first.", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            try {
                Map<String, Object> res = apiClient.shareReportViaWhatsApp(
                        documentIdField.getValue().longValue(),
                        Map.of(
                                "sendToStudent", Boolean.TRUE.equals(sendToStudent.getValue()),
                                "sendToParents", Boolean.TRUE.equals(sendToParents.getValue()),
                                "expiresInHours", expiryHours.getValue() == null ? 48 : expiryHours.getValue()));
                Object outcomes = res.get("outcomes");
                if (outcomes instanceof List<?> list) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> rows = (List<Map<String, Object>>) list;
                    outcomeGrid.setItems(rows);
                }
                Notification.show("WhatsApp delivery processed.", 3000, Notification.Position.TOP_CENTER);
            } catch (Exception ex) {
                Notification.show("WhatsApp share failed: " + ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });

        add(new H3("2. Share Secure Report Link via WhatsApp"),
                new HorizontalLayout(documentIdField, expiryHours, sendToStudent, sendToParents, shareBtn),
                outcomeGrid);
    }
}
