package edu.kvgce.campus360.backend.reporting.dto;

import edu.kvgce.campus360.backend.reporting.entity.CommunicationChannel;
import edu.kvgce.campus360.backend.reporting.entity.ReportType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public final class ReportingDtos {

    private ReportingDtos() {}

    public record GenerateReportCardRequest(
            @NotNull Long studentId,
            @NotNull Long academicYearId,
            @NotNull Long semesterId,
            @NotNull ReportType reportType,
            String mentorRemarks
    ) {}

    public record ReportCardVersionResponse(
            Long reportCardId,
            Long versionId,
            Long documentId,
            int versionNumber,
            ReportType reportType,
            String fileName,
            String checksumSha256,
            LocalDateTime generatedAt
    ) {}

    public record ShareReportRequest(
            boolean sendToStudent,
            boolean sendToParents,
            @Min(1) @Max(168) Integer expiresInHours
    ) {}

    public record ShareTargetOutcome(
            String recipientRole,
            String recipientName,
            String phone,
            CommunicationChannel channel,
            String deliveryStatus,
            String messagePreview,
            String secureDownloadUrl,
            String whatsappClickToChatUrl
    ) {}

    public record ShareReportResponse(
            Long reportDocumentId,
            LocalDateTime linkExpiresAt,
            List<ShareTargetOutcome> outcomes
    ) {}
}
