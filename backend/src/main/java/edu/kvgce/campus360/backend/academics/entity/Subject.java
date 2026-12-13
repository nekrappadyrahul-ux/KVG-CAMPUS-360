package edu.kvgce.campus360.backend.academics.entity;

import edu.kvgce.campus360.backend.institution.entity.Programme;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private Programme programme;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "subject_code", nullable = false, length = 40)
    private String subjectCode;

    @Column(name = "subject_name", nullable = false, length = 255)
    private String subjectName;

    @Column(name = "cie_max", nullable = false)
    private int cieMax = 50;

    @Column(name = "see_max", nullable = false)
    private int seeMax = 50;

    @Column(name = "is_zero_credit", nullable = false)
    private boolean zeroCredit = false;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public Programme getProgramme() { return programme; }
    public void setProgramme(Programme programme) { this.programme = programme; }
    public int getSemesterNumber() { return semesterNumber; }
    public void setSemesterNumber(int semesterNumber) { this.semesterNumber = semesterNumber; }
    public String getSubjectCode() { return subjectCode; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public int getCieMax() { return cieMax; }
    public void setCieMax(int cieMax) { this.cieMax = cieMax; }
    public int getSeeMax() { return seeMax; }
    public void setSeeMax(int seeMax) { this.seeMax = seeMax; }
    public boolean isZeroCredit() { return zeroCredit; }
    public void setZeroCredit(boolean zeroCredit) { this.zeroCredit = zeroCredit; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
