package edu.kvgce.campus360.backend.assessment.entity;

import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "results")
public class Result {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_version_id", nullable = false)
    private SchemeVersion schemeVersion;

    @Column(name = "result_version", nullable = false)
    private int resultVersion = 1;

    @Column(name = "total_credits_registered", nullable = false, precision = 6, scale = 2)
    private BigDecimal totalCreditsRegistered;

    @Column(name = "total_credits_earned", nullable = false, precision = 6, scale = 2)
    private BigDecimal totalCreditsEarned;

    @Column(precision = 4, scale = 2)
    private BigDecimal sgpa;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(length = 80)
    private String classification;

    @Column(name = "calculation_breakdown_json", nullable = false, columnDefinition = "JSON")
    private String calculationBreakdownJson;

    @Column(nullable = false)
    private boolean published = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "published_by")
    private Long publishedBy;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Semester getSemester() { return semester; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public SchemeVersion getSchemeVersion() { return schemeVersion; }
    public void setSchemeVersion(SchemeVersion schemeVersion) { this.schemeVersion = schemeVersion; }
    public int getResultVersion() { return resultVersion; }
    public void setResultVersion(int resultVersion) { this.resultVersion = resultVersion; }
    public BigDecimal getTotalCreditsRegistered() { return totalCreditsRegistered; }
    public void setTotalCreditsRegistered(BigDecimal totalCreditsRegistered) { this.totalCreditsRegistered = totalCreditsRegistered; }
    public BigDecimal getTotalCreditsEarned() { return totalCreditsEarned; }
    public void setTotalCreditsEarned(BigDecimal totalCreditsEarned) { this.totalCreditsEarned = totalCreditsEarned; }
    public BigDecimal getSgpa() { return sgpa; }
    public void setSgpa(BigDecimal sgpa) { this.sgpa = sgpa; }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
    public BigDecimal getPercentage() { return percentage; }
    public void setPercentage(BigDecimal percentage) { this.percentage = percentage; }
    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }
    public String getCalculationBreakdownJson() { return calculationBreakdownJson; }
    public void setCalculationBreakdownJson(String calculationBreakdownJson) { this.calculationBreakdownJson = calculationBreakdownJson; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public Long getPublishedBy() { return publishedBy; }
    public void setPublishedBy(Long publishedBy) { this.publishedBy = publishedBy; }
}
