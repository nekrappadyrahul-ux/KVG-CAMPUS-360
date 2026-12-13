package edu.kvgce.campus360.backend.reporting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "report_card_versions")
public class ReportCardVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_card_id", nullable = false)
    private ReportCard reportCard;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "snapshot_payload_json", nullable = false, columnDefinition = "JSON")
    private String snapshotPayloadJson;

    @Column(name = "result_id")
    private Long resultId;

    @Column(name = "generated_by", nullable = false)
    private Long generatedBy;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private LocalDateTime generatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public ReportCard getReportCard() { return reportCard; }
    public void setReportCard(ReportCard reportCard) { this.reportCard = reportCard; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public String getSnapshotPayloadJson() { return snapshotPayloadJson; }
    public void setSnapshotPayloadJson(String snapshotPayloadJson) { this.snapshotPayloadJson = snapshotPayloadJson; }
    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }
    public Long getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(Long generatedBy) { this.generatedBy = generatedBy; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
}
