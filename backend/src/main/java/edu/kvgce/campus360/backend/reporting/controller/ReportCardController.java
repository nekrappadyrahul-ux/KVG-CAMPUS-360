package edu.kvgce.campus360.backend.reporting.controller;

import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.GenerateReportCardRequest;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ReportCardVersionResponse;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ShareReportRequest;
import edu.kvgce.campus360.backend.reporting.dto.ReportingDtos.ShareReportResponse;
import edu.kvgce.campus360.backend.reporting.service.ReportCardService;
import edu.kvgce.campus360.backend.reporting.service.ReportCardService.DownloadedReport;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportCardController {

    private final ReportCardService service;

    public ReportCardController(ReportCardService service) {
        this.service = service;
    }

    @PostMapping("/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('REPORT_CARD_GENERATE') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('RESULTS_PUBLISH')")
    public ReportCardVersionResponse generate(@Valid @RequestBody GenerateReportCardRequest req) {
        return service.generateReportCard(req);
    }

    @PostMapping("/documents/{documentId}/share-whatsapp")
    @PreAuthorize("@perm.has('WHATSAPP_NOTIFY') or @perm.has('REPORT_CARD_GENERATE') or @perm.has('RESULTS_PUBLISH')")
    public ShareReportResponse shareWhatsApp(
            @PathVariable Long documentId,
            @Valid @RequestBody ShareReportRequest req) {
        return service.shareReportViaWhatsApp(documentId, req);
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<byte[]> download(
            @PathVariable Long documentId,
            @RequestParam(required = false) String token) {
        DownloadedReport dl = service.downloadReport(documentId, token);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(dl.fileName()).build());
        return new ResponseEntity<>(dl.bytes(), headers, HttpStatus.OK);
    }
}
