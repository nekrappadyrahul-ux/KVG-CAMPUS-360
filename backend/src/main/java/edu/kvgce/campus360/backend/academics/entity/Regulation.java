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

@Entity
@Table(name = "regulations")
public class Regulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_version_id", nullable = false)
    private SchemeVersion schemeVersion;

    @Column(name = "rule_key", nullable = false, length = 100)
    private String ruleKey;

    @Column(name = "rule_value_json", nullable = false, columnDefinition = "JSON")
    private String ruleValueJson;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false,
            columnDefinition = "ENUM('AWAITING_VERIFICATION','VERIFIED')")
    private RegulationVerificationStatus verificationStatus = RegulationVerificationStatus.AWAITING_VERIFICATION;

    @Column(name = "circular_reference", length = 255)
    private String circularReference;

    public Long getId() { return id; }
    public SchemeVersion getSchemeVersion() { return schemeVersion; }
    public void setSchemeVersion(SchemeVersion schemeVersion) { this.schemeVersion = schemeVersion; }
    public String getRuleKey() { return ruleKey; }
    public void setRuleKey(String ruleKey) { this.ruleKey = ruleKey; }
    public String getRuleValueJson() { return ruleValueJson; }
    public void setRuleValueJson(String ruleValueJson) { this.ruleValueJson = ruleValueJson; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public RegulationVerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(RegulationVerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getCircularReference() { return circularReference; }
    public void setCircularReference(String circularReference) { this.circularReference = circularReference; }
}
