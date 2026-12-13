package edu.kvgce.campus360.backend.academics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "scheme_versions")
public class SchemeVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_id", nullable = false)
    private Scheme scheme;

    @Column(name = "version_code", nullable = false, length = 40)
    private String versionCode;

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false,
            columnDefinition = "ENUM('AWAITING_VERIFICATION','VERIFIED','DEPRECATED')")
    private VerificationStatus verificationStatus = VerificationStatus.AWAITING_VERIFICATION;

    @Column(name = "official_source_reference", length = 500)
    private String officialSourceReference;

    @Column(name = "source_document_path", length = 500)
    private String sourceDocumentPath;

    @Column(name = "cie_max_marks")
    private Integer cieMaxMarks;

    @Column(name = "see_max_marks")
    private Integer seeMaxMarks;

    @Column(name = "min_cie_percent", precision = 5, scale = 2)
    private BigDecimal minCiePercent;

    @Column(name = "min_see_percent", precision = 5, scale = 2)
    private BigDecimal minSeePercent;

    @Column(name = "min_total_percent", precision = 5, scale = 2)
    private BigDecimal minTotalPercent;

    @Enumerated(EnumType.STRING)
    @Column(name = "percentage_formula_type", nullable = false,
            columnDefinition = "ENUM('CGPA_TIMES_10','CGPA_MINUS_0_75_TIMES_10','CUSTOM')")
    private PercentageFormulaType percentageFormulaType = PercentageFormulaType.CGPA_TIMES_10;

    @Column(name = "include_failed_in_sgpa_denominator", nullable = false)
    private boolean includeFailedInSgpaDenominator = true;

    @Column(name = "first_year_max_failed_credits")
    private Integer firstYearMaxFailedCredits;

    @Column(name = "max_duration_regular_years")
    private Integer maxDurationRegularYears;

    @Column(name = "max_duration_lateral_years")
    private Integer maxDurationLateralYears;

    @Column(name = "min_attendance_percent", precision = 5, scale = 2)
    private BigDecimal minAttendancePercent;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    public Long getId() { return id; }
    public Scheme getScheme() { return scheme; }
    public void setScheme(Scheme scheme) { this.scheme = scheme; }
    public String getVersionCode() { return versionCode; }
    public void setVersionCode(String versionCode) { this.versionCode = versionCode; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getOfficialSourceReference() { return officialSourceReference; }
    public void setOfficialSourceReference(String officialSourceReference) { this.officialSourceReference = officialSourceReference; }
    public String getSourceDocumentPath() { return sourceDocumentPath; }
    public void setSourceDocumentPath(String sourceDocumentPath) { this.sourceDocumentPath = sourceDocumentPath; }
    public Integer getCieMaxMarks() { return cieMaxMarks; }
    public void setCieMaxMarks(Integer cieMaxMarks) { this.cieMaxMarks = cieMaxMarks; }
    public Integer getSeeMaxMarks() { return seeMaxMarks; }
    public void setSeeMaxMarks(Integer seeMaxMarks) { this.seeMaxMarks = seeMaxMarks; }
    public BigDecimal getMinCiePercent() { return minCiePercent; }
    public void setMinCiePercent(BigDecimal minCiePercent) { this.minCiePercent = minCiePercent; }
    public BigDecimal getMinSeePercent() { return minSeePercent; }
    public void setMinSeePercent(BigDecimal minSeePercent) { this.minSeePercent = minSeePercent; }
    public BigDecimal getMinTotalPercent() { return minTotalPercent; }
    public void setMinTotalPercent(BigDecimal minTotalPercent) { this.minTotalPercent = minTotalPercent; }
    public PercentageFormulaType getPercentageFormulaType() { return percentageFormulaType; }
    public void setPercentageFormulaType(PercentageFormulaType percentageFormulaType) { this.percentageFormulaType = percentageFormulaType; }
    public boolean isIncludeFailedInSgpaDenominator() { return includeFailedInSgpaDenominator; }
    public void setIncludeFailedInSgpaDenominator(boolean includeFailedInSgpaDenominator) { this.includeFailedInSgpaDenominator = includeFailedInSgpaDenominator; }
    public Integer getFirstYearMaxFailedCredits() { return firstYearMaxFailedCredits; }
    public void setFirstYearMaxFailedCredits(Integer firstYearMaxFailedCredits) { this.firstYearMaxFailedCredits = firstYearMaxFailedCredits; }
    public Integer getMaxDurationRegularYears() { return maxDurationRegularYears; }
    public void setMaxDurationRegularYears(Integer maxDurationRegularYears) { this.maxDurationRegularYears = maxDurationRegularYears; }
    public Integer getMaxDurationLateralYears() { return maxDurationLateralYears; }
    public void setMaxDurationLateralYears(Integer maxDurationLateralYears) { this.maxDurationLateralYears = maxDurationLateralYears; }
    public BigDecimal getMinAttendancePercent() { return minAttendancePercent; }
    public void setMinAttendancePercent(BigDecimal minAttendancePercent) { this.minAttendancePercent = minAttendancePercent; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
}
