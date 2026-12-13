package edu.kvgce.campus360.backend.staff.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import edu.kvgce.campus360.backend.staff.dto.EmploymentRecordResponse;
import edu.kvgce.campus360.backend.staff.dto.StaffResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class StaffExportService {

    public byte[] exportDirectoryExcel(List<StaffResponse> staffList) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Staff Directory");
            Row header = sheet.createRow(0);
            String[] cols = {"Employee ID", "Full Name", "Designation", "Department", "Official Email", "Phone", "Joining Date", "Status"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            int rowIdx = 1;
            for (StaffResponse s : staffList) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nullSafe(s.employeeCode()));
                row.createCell(1).setCellValue(nullSafe(s.fullName()));
                row.createCell(2).setCellValue(nullSafe(s.designationTitle()));
                row.createCell(3).setCellValue(nullSafe(s.departmentCode()));
                row.createCell(4).setCellValue(nullSafe(s.officialEmail()));
                row.createCell(5).setCellValue(nullSafe(s.personalPhone()));
                row.createCell(6).setCellValue(s.joiningDate() != null ? s.joiningDate().toString() : "");
                row.createCell(7).setCellValue(s.employmentStatus() != null ? s.employmentStatus().name() : "");
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    public byte[] exportServiceHistoryPdf(StaffResponse staff, List<EmploymentRecordResponse> history) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
        doc.add(new Paragraph("K.V.G. College of Engineering, Sullia - Staff Service Record", titleFont));
        doc.add(new Paragraph("Employee: " + staff.fullName() + " (" + staff.employeeCode() + ")", bodyFont));
        doc.add(new Paragraph("Current Status: " + staff.employmentStatus() + " | Email: " + staff.officialEmail(), bodyFont));
        doc.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.addCell("Designation");
        table.addCell("Department");
        table.addCell("Status");
        table.addCell("Effective From");
        table.addCell("Effective To");
        for (EmploymentRecordResponse r : history) {
            table.addCell(nullSafe(r.designationTitle()));
            table.addCell(nullSafe(r.departmentCode()));
            table.addCell(nullSafe(r.employmentStatus()));
            table.addCell(r.effectiveFrom() != null ? r.effectiveFrom().toString() : "");
            table.addCell(r.effectiveTo() != null ? r.effectiveTo().toString() : "Present");
        }
        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
