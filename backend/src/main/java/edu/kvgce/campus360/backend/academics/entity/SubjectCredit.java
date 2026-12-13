package edu.kvgce.campus360.backend.academics.entity;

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

@Entity
@Table(name = "subject_credits")
public class SubjectCredit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_version_id", nullable = false)
    private SchemeVersion schemeVersion;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal credits;

    @Column(name = "lecture_hours", nullable = false)
    private int lectureHours = 0;

    @Column(name = "tutorial_hours", nullable = false)
    private int tutorialHours = 0;

    @Column(name = "practical_hours", nullable = false)
    private int practicalHours = 0;

    public Long getId() { return id; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public SchemeVersion getSchemeVersion() { return schemeVersion; }
    public void setSchemeVersion(SchemeVersion schemeVersion) { this.schemeVersion = schemeVersion; }
    public BigDecimal getCredits() { return credits; }
    public void setCredits(BigDecimal credits) { this.credits = credits; }
    public int getLectureHours() { return lectureHours; }
    public void setLectureHours(int lectureHours) { this.lectureHours = lectureHours; }
    public int getTutorialHours() { return tutorialHours; }
    public void setTutorialHours(int tutorialHours) { this.tutorialHours = tutorialHours; }
    public int getPracticalHours() { return practicalHours; }
    public void setPracticalHours(int practicalHours) { this.practicalHours = practicalHours; }
}
