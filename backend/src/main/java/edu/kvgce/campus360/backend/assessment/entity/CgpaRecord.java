package edu.kvgce.campus360.backend.assessment.entity;

import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.student.entity.Student;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "cgpa_records")
public class CgpaRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "up_to_semester_id", nullable = false)
    private Semester upToSemester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_version_id", nullable = false)
    private SchemeVersion schemeVersion;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "progression_status", nullable = false,
            columnDefinition = "ENUM('ELIGIBLE','NOT_ELIGIBLE','PENDING_VERIFICATION')")
    private ProgressionStatus progressionStatus = ProgressionStatus.PENDING_VERIFICATION;

    @Column(name = "progression_explanation", columnDefinition = "TEXT")
    private String progressionExplanation;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Semester getUpToSemester() { return upToSemester; }
    public void setUpToSemester(Semester upToSemester) { this.upToSemester = upToSemester; }
    public SchemeVersion getSchemeVersion() { return schemeVersion; }
    public void setSchemeVersion(SchemeVersion schemeVersion) { this.schemeVersion = schemeVersion; }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
    public BigDecimal getPercentage() { return percentage; }
    public void setPercentage(BigDecimal percentage) { this.percentage = percentage; }
    public ProgressionStatus getProgressionStatus() { return progressionStatus; }
    public void setProgressionStatus(ProgressionStatus progressionStatus) { this.progressionStatus = progressionStatus; }
    public String getProgressionExplanation() { return progressionExplanation; }
    public void setProgressionExplanation(String progressionExplanation) { this.progressionExplanation = progressionExplanation; }
    public LocalDateTime getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(LocalDateTime calculatedAt) { this.calculatedAt = calculatedAt; }
}
