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
@Table(name = "sgpa_records")
public class SgpaRecord {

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

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal sgpa;

    @Column(name = "credit_points_sum", nullable = false, precision = 8, scale = 2)
    private BigDecimal creditPointsSum;

    @Column(name = "applicable_credits_sum", nullable = false, precision = 6, scale = 2)
    private BigDecimal applicableCreditsSum;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Semester getSemester() { return semester; }
    public void setSemester(Semester semester) { this.semester = semester; }
    public SchemeVersion getSchemeVersion() { return schemeVersion; }
    public void setSchemeVersion(SchemeVersion schemeVersion) { this.schemeVersion = schemeVersion; }
    public BigDecimal getSgpa() { return sgpa; }
    public void setSgpa(BigDecimal sgpa) { this.sgpa = sgpa; }
    public BigDecimal getCreditPointsSum() { return creditPointsSum; }
    public void setCreditPointsSum(BigDecimal creditPointsSum) { this.creditPointsSum = creditPointsSum; }
    public BigDecimal getApplicableCreditsSum() { return applicableCreditsSum; }
    public void setApplicableCreditsSum(BigDecimal applicableCreditsSum) { this.applicableCreditsSum = applicableCreditsSum; }
    public LocalDateTime getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(LocalDateTime calculatedAt) { this.calculatedAt = calculatedAt; }
}
