package edu.kvgce.campus360.backend.campus.entity;

import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.staff.entity.Employee;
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
@Table(name = "projects")
public class Project {
    public enum ProjectType { MINI_PROJECT, MAJOR_PROJECT, FINAL_YEAR, COMMUNITY_PROJECT, RESEARCH }
    public enum ProjectStatus { PROPOSED, APPROVED, IN_PROGRESS, DEMONSTRATED, COMPLETED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "project_type", nullable = false,
            columnDefinition = "ENUM('MINI_PROJECT','MAJOR_PROJECT','FINAL_YEAR','COMMUNITY_PROJECT','RESEARCH')")
    private ProjectType projectType;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(name = "problem_statement", columnDefinition = "TEXT")
    private String problemStatement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guide_employee_id", nullable = false)
    private Employee guide;

    @Column(name = "co_guide_employee_id")
    private Long coGuideEmployeeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('PROPOSED','APPROVED','IN_PROGRESS','DEMONSTRATED','COMPLETED')")
    private ProjectStatus status = ProjectStatus.PROPOSED;

    public Long getId() { return id; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public ProjectType getProjectType() { return projectType; }
    public void setProjectType(ProjectType projectType) { this.projectType = projectType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getProblemStatement() { return problemStatement; }
    public void setProblemStatement(String problemStatement) { this.problemStatement = problemStatement; }
    public Employee getGuide() { return guide; }
    public void setGuide(Employee guide) { this.guide = guide; }
    public Long getCoGuideEmployeeId() { return coGuideEmployeeId; }
    public void setCoGuideEmployeeId(Long coGuideEmployeeId) { this.coGuideEmployeeId = coGuideEmployeeId; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
}
