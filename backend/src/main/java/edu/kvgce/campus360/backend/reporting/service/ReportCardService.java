package edu.kvgce.campus360.backend.reporting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import edu.kvgce.campus360.backend.assessment.entity.Grade;
import edu.kvgce.campus360.backend.assessment.entity.Result;
import edu.kvgce.campus360.backend.assessment.repository.GradeRepository;
import edu.kvgce.campus360.backend.assessment.repository.ResultRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.GenerateReportCardRequest;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ReportCardVersionResponse;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ShareReportRequest;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ShareReportResponse;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ShareTargetOutcome;
import edu.kvgce.campus360.backend.reporting.entity.CommunicationChannel;
import edu.kvgce.campus360.backend.reporting.entity.DocumentAccessToken;
import edu.kvgce.campus360.backend.reporting.entity.ParentCommunication;
import edu.kvgce.campus360.backend.reporting.entity.ReportCard;
import edu.kvgce.campus360.backend.reporting.entity.ReportCardVersion;
import edu.kvgce.campus360.backend.reporting.entity.ReportDocument;
import edu.kvgce.campus360.backend.reporting.repository.DocumentAccessTokenRepository;
import edu.kvgce.campus360.backend.reporting.repository.ParentCommunicationRepository;
import edu.kvgce.campus360.backend.reporting.repository.ReportCardRepository;
import edu.kvgce.campus360.backend.reporting.repository.ReportCardVersionRepository;
import edu.kvgce.campus360.backend.reporting.repository.ReportDocumentRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.entity.StudentGuardian;
import edu.kvgce.campus360.backend.student.repository.StudentGuardianRepository;
import edu.kvgce.campus360.backend.student.service.StudentService;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportCardService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReportCardRepository reportCardRepository;
    private final ReportCardVersionRepository versionRepository;
    private final ReportDocumentRepository documentRepository;
    private final DocumentAccessTokenRepository tokenRepository;
    private final ParentCommunicationRepository parentCommRepository;
    private final StudentService studentService;
    private final StudentGuardianRepository studentGuardianRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final GradeRepository gradeRepository;
    private final ResultRepository resultRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;
    private final WhatsAppProperties whatsAppProperties;
    private final ObjectMapper objectMapper;
    private final Path storageRoot;

    public ReportCardService(
            ReportCardRepository reportCardRepository,
            ReportCardVersionRepository versionRepository,
            ReportDocumentRepository documentRepository,
            DocumentAccessTokenRepository tokenRepository,
            ParentCommunicationRepository parentCommRepository,
            StudentService studentService,
            StudentGuardianRepository studentGuardianRepository,
            AcademicYearRepository academicYearRepository,
            SemesterRepository semesterRepository,
            GradeRepository gradeRepository,
            ResultRepository resultRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService,
            WhatsAppProperties whatsAppProperties,
            ObjectMapper objectMapper,
            @Value("${kvg.storage.root:./storage/uploads}") String storageRootDir) {
        this.reportCardRepository = reportCardRepository;
        this.versionRepository = versionRepository;
        this.documentRepository = documentRepository;
        this.tokenRepository = tokenRepository;
        this.parentCommRepository = parentCommRepository;
        this.studentService = studentService;
        this.studentGuardianRepository = studentGuardianRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.gradeRepository = gradeRepository;
        this.resultRepository = resultRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
        this.whatsAppProperties = whatsAppProperties;
        this.objectMapper = objectMapper;
        this.storageRoot = Paths.get(storageRootDir, "report-cards").toAbsolutePath().normalize();
    }

    @Transactional
    public ReportCardVersionResponse generateReportCard(GenerateReportCardRequest req) {
        Student student = studentService.requireStudent(req.studentId());
        studentService.enforceReadAccess(student);

        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACADEMIC_YEAR_NOT_FOUND",
                        "Academic year not found: " + req.academicYearId()));
        Semester semester = semesterRepository.findById(req.semesterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND",
                        "Semester not found: " + req.semesterId()));

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();

        ReportCard card = reportCardRepository
                .findByStudentIdAndSemesterIdAndReportType(student.getId(), semester.getId(), req.reportType())
                .orElse(null);
        int nextVer;
        if (card == null) {
            card = new ReportCard();
            card.setStudent(student);
            card.setAcademicYear(ay);
            card.setSemester(semester);
            card.setReportType(req.reportType());
            card.setCurrentVersion(1);
            card.setGeneratedBy(actor.getUserId());
            card = reportCardRepository.save(card);
            nextVer = 1;
        } else {
            nextVer = card.getCurrentVersion() + 1;
            card.setCurrentVersion(nextVer);
            card = reportCardRepository.save(card);
        }

        List<Grade> grades = gradeRepository
                .findByStudentIdAndSemesterIdOrderBySubjectIdAscAttemptNumberDesc(student.getId(), semester.getId());
        Map<Long, Grade> latestGrades = new LinkedHashMap<>();
        for (Grade g : grades) {
            latestGrades.putIfAbsent(g.getSubject().getId(), g);
        }
        Result latestResult = resultRepository
                .findTopByStudentIdAndSemesterIdOrderByResultVersionDesc(student.getId(), semester.getId())
                .orElse(null);

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("studentId", student.getId());
        snapshot.put("usn", student.getUsn());
        snapshot.put("fullName", student.getFullName());
        snapshot.put("semesterNumber", semester.getSemesterNumber());
        snapshot.put("reportType", req.reportType().name());
        snapshot.put("version", nextVer);
        snapshot.put("sgpa", latestResult != null ? latestResult.getSgpa() : null);
        snapshot.put("cgpa", latestResult != null ? latestResult.getCgpa() : null);
        snapshot.put("mentorRemarks", req.mentorRemarks());

        String snapshotJson;
        try {
            snapshotJson = objectMapper.writeValueAsString(snapshot);
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "JSON_ERROR", "Snapshot serialization failed");
        }

        ReportCardVersion version = new ReportCardVersion();
        version.setReportCard(card);
        version.setVersionNumber(nextVer);
        version.setSnapshotPayloadJson(snapshotJson);
        version.setResultId(latestResult != null ? latestResult.getId() : null);
        version.setGeneratedBy(actor.getUserId());
        version = versionRepository.save(version);

        byte[] pdfBytes = buildReportPdf(student, ay, semester, req, nextVer, new ArrayList<>(latestGrades.values()), latestResult);
        String sha256 = sha256Hex(pdfBytes);
        String fileName = "KVGCE_Report_" + (student.getUsn() != null ? student.getUsn() : student.getAdmissionNumber())
                + "_Sem" + semester.getSemesterNumber() + "_v" + nextVer + ".pdf";
        Path filePath = storageRoot.resolve(fileName);
        try {
            Files.createDirectories(storageRoot);
            Files.write(filePath, pdfBytes);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF_STORAGE_ERROR",
                    "Failed to persist report PDF");
        }

        ReportDocument doc = new ReportDocument();
        doc.setReportCardVersion(version);
        doc.setFileName(fileName);
        doc.setStoragePath(filePath.toString());
        doc.setChecksumSha256(sha256);
        doc = documentRepository.save(doc);

        auditService.record(actor.getUserId(), actor.getUsername(), "REPORT_CARD_GENERATED",
                "report_card_versions", version.getId().toString(),
                null, "\"v" + nextVer + "\"",
                "Generated " + req.reportType().name() + " report card for student " + student.getId(),
                "APPROVED", actor.getUserId(), null, null);

        return new ReportCardVersionResponse(
                card.getId(), version.getId(), doc.getId(), nextVer,
                req.reportType(), doc.getFileName(), doc.getChecksumSha256(), version.getGeneratedAt());
    }

    @Transactional
    public ShareReportResponse shareReportViaWhatsApp(Long documentId, ShareReportRequest req) {
        ReportDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND",
                        "Report document not found: " + documentId));
        Student student = doc.getReportCardVersion().getReportCard().getStudent();
        studentService.enforceReadAccess(student);

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        int hours = req.expiresInHours() != null ? req.expiresInHours() : 48;
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(hours);
        List<ShareTargetOutcome> outcomes = new ArrayList<>();

        boolean apiConfigured = whatsAppProperties.isEnabled()
                && whatsAppProperties.getPhoneNumberId() != null && !whatsAppProperties.getPhoneNumberId().isBlank()
                && whatsAppProperties.getAccessToken() != null && !whatsAppProperties.getAccessToken().isBlank();

        if (req.sendToStudent()) {
            String rawToken = issueToken(doc, student.getUser() != null ? student.getUser().getId() : null, expiresAt, actor.getUserId());
            String dlUrl = "/api/v1/reports/documents/" + doc.getId() + "/download?token=" + rawToken;
            String msg = "Dear Student, your KVG academic progress report is available. "
                    + "Please review your attendance, internal assessment and semester performance using the secure link: " + dlUrl;
            String waUrl = buildClickToChatUrl(student.getPhone(), msg);
            outcomes.add(new ShareTargetOutcome(
                    "STUDENT", student.getFullName(), student.getPhone(),
                    apiConfigured ? CommunicationChannel.WHATSAPP_API : CommunicationChannel.WHATSAPP_DEEP_LINK,
                    apiConfigured ? "QUEUED_API" : "CLICK_TO_CHAT_READY",
                    msg, dlUrl, waUrl));
        }

        if (req.sendToParents()) {
            List<StudentGuardian> guardians = studentGuardianRepository.findByStudentId(student.getId());
            for (StudentGuardian sg : guardians) {
                if (!sg.isCanReceiveReports()) {
                    outcomes.add(new ShareTargetOutcome(
                            "PARENT", sg.getGuardian().getFullName(), sg.getGuardian().getPhone(),
                            CommunicationChannel.WHATSAPP_DEEP_LINK,
                            "SKIPPED_NO_CONSENT",
                            "Guardian communication consent not granted.", null, null));
                    continue;
                }
                Long guardianUserId = sg.getGuardian().getUser() != null ? sg.getGuardian().getUser().getId() : null;
                String rawToken = issueToken(doc, guardianUserId, expiresAt, actor.getUserId());
                String dlUrl = "/api/v1/reports/documents/" + doc.getId() + "/download?token=" + rawToken;
                String msg = "Dear Parent/Guardian, the academic progress report for your ward ("
                        + student.getFullName() + ") is available. It includes attendance, internal marks, "
                        + "examination results and academic progress. Secure link: " + dlUrl;
                String waUrl = buildClickToChatUrl(sg.getGuardian().getPhone(), msg);

                CommunicationChannel ch = apiConfigured
                        ? CommunicationChannel.WHATSAPP_API
                        : CommunicationChannel.WHATSAPP_DEEP_LINK;
                String status = apiConfigured ? "QUEUED_API" : "CLICK_TO_CHAT_READY";

                ParentCommunication pc = new ParentCommunication();
                pc.setStudent(student);
                pc.setGuardian(sg.getGuardian());
                pc.setSenderUserId(actor.getUserId());
                pc.setChannel(ch);
                pc.setSubject("KVG Academic Progress Report");
                pc.setMessagePreview(msg);
                pc.setDeliveryStatus(status);
                parentCommRepository.save(pc);

                outcomes.add(new ShareTargetOutcome(
                        "PARENT", sg.getGuardian().getFullName(), sg.getGuardian().getPhone(),
                        ch, status, msg, dlUrl, waUrl));
            }
        }

        return new ShareReportResponse(doc.getId(), expiresAt, outcomes);
    }

    @Transactional
    public DownloadedReport downloadReport(Long documentId, String rawToken) {
        ReportDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND",
                        "Report document not found: " + documentId));

        if (rawToken != null && !rawToken.isBlank()) {
            String hash = sha256Hex(rawToken.getBytes(StandardCharsets.UTF_8));
            DocumentAccessToken dat = tokenRepository.findByTokenHash(hash)
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "INVALID_DOCUMENT_TOKEN",
                            "Invalid or unknown document access token."));
            if (!dat.getReportDocument().getId().equals(documentId)
                    || dat.isRevoked()
                    || dat.getExpiresAt().isBefore(LocalDateTime.now())
                    || dat.getDownloadCount() >= dat.getMaxDownloads()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DOCUMENT_TOKEN_EXPIRED",
                        "Document access token is expired, revoked, or exceeded max downloads.");
            }
            dat.setDownloadCount(dat.getDownloadCount() + 1);
            tokenRepository.save(dat);
        } else {
            // Require authenticated authorized reader if no token
            try {
                scopeSecurityService.requireCurrentUser();
            } catch (IllegalStateException ex) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED",
                        "Authentication or valid document access token is required.");
            }
            Student student = doc.getReportCardVersion().getReportCard().getStudent();
            studentService.enforceReadAccess(student);
        }

        try {
            byte[] bytes = Files.readAllBytes(Paths.get(doc.getStoragePath()));
            return new DownloadedReport(doc.getFileName(), bytes);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_FILE_MISSING",
                    "Report PDF file missing from storage.");
        }
    }

    private String issueToken(ReportDocument doc, Long intendedUserId, LocalDateTime expiresAt, Long createdBy) {
        byte[] rnd = new byte[24];
        RANDOM.nextBytes(rnd);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(rnd);

        DocumentAccessToken dat = new DocumentAccessToken();
        dat.setReportDocument(doc);
        dat.setTokenHash(sha256Hex(raw.getBytes(StandardCharsets.UTF_8)));
        dat.setIntendedUserId(intendedUserId);
        dat.setExpiresAt(expiresAt);
        dat.setMaxDownloads(5);
        dat.setCreatedBy(createdBy);
        tokenRepository.save(dat);
        return raw;
    }

    private String buildClickToChatUrl(String phone, String msg) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String digits = phone.replaceAll("[^0-9]", "");
        return "https://wa.me/" + digits + "?text=" + URLEncoder.encode(msg, StandardCharsets.UTF_8);
    }

    private byte[] buildReportPdf(
            Student student, AcademicYear ay, Semester sem, GenerateReportCardRequest req,
            int version, List<Grade> grades, Result result) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(pdf, out);
        pdf.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new Color(15, 45, 92));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);

        Paragraph header = new Paragraph("K.V.G. COLLEGE OF ENGINEERING, SULLIA (D.K.)", titleFont);
        header.setAlignment(Element.ALIGN_CENTER);
        pdf.add(header);

        Paragraph sub = new Paragraph("Affiliated to VTU, Belagavi | KVG CAMPUS 360 — "
                + req.reportType().name() + " (Internal Report v" + version + ")", subFont);
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingAfter(12);
        pdf.add(sub);

        pdf.add(new Paragraph("Student: " + student.getFullName()
                + "   |   USN: " + (student.getUsn() != null ? student.getUsn() : "N/A")
                + "   |   Sem: " + sem.getSemesterNumber()
                + "   |   AY: " + ay.getYearLabel(), boldFont));
        pdf.add(new Paragraph("Generated On: "
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), subFont));
        pdf.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(6);
        table.setWidthPercentage(100);
        for (String h : List.of("Subject Code", "Subject", "CIE", "SEE", "Total", "Grade / Status")) {
            PdfPCell c = new PdfPCell(new Phrase(h, boldFont));
            c.setBackgroundColor(new Color(230, 238, 248));
            c.setPadding(5);
            table.addCell(c);
        }
        if (grades.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("No published subject grades recorded yet.", cellFont));
            empty.setColspan(6);
            empty.setPadding(6);
            table.addCell(empty);
        } else {
            for (Grade g : grades) {
                table.addCell(new Phrase(g.getSubject().getSubjectCode(), cellFont));
                table.addCell(new Phrase(g.getSubject().getSubjectName(), cellFont));
                table.addCell(new Phrase(g.getCieMarks() != null ? g.getCieMarks().toPlainString() : "-", cellFont));
                table.addCell(new Phrase(g.getSeeMarks() != null ? g.getSeeMarks().toPlainString() : "-", cellFont));
                table.addCell(new Phrase(g.getTotalMarks() != null ? g.getTotalMarks().toPlainString() : "-", cellFont));
                table.addCell(new Phrase(g.getGradeLetter() + " (" + g.getResultStatus().name() + ")", cellFont));
            }
        }
        pdf.add(table);

        if (result != null) {
            Paragraph summary = new Paragraph("SGPA: " + result.getSgpa()
                    + "   |   Credits Earned: " + result.getTotalCreditsEarned(), boldFont);
            summary.setSpacingBefore(10);
            pdf.add(summary);
        }
        if (req.mentorRemarks() != null && !req.mentorRemarks().isBlank()) {
            Paragraph rem = new Paragraph("Mentor Remarks: " + req.mentorRemarks(), subFont);
            rem.setSpacingBefore(8);
            pdf.add(rem);
        }
        pdf.close();
        return out.toByteArray();
    }

    private String sha256Hex(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record DownloadedReport(String fileName, byte[] bytes) {}
}
