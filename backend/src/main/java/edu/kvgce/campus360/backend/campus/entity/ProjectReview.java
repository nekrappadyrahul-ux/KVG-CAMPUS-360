package edu.kvgce.campus360.backend.campus.entity;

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
import java.time.LocalDate;

@Entity
@Table(name = "project_reviews")
public class ProjectReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "review_stage", nullable = false, length = 100)
    private String reviewStage;

    @Column(name = "review_date", nullable = false)
    private LocalDate reviewDate;

    @Column(precision = 6, scale = 2)
    private BigDecimal marks;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    @Column(name = "reviewer_employee_id", nullable = false)
    private Long reviewerEmployeeId;

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public String getReviewStage() { return reviewStage; }
    public void setReviewStage(String reviewStage) { this.reviewStage = reviewStage; }
    public LocalDate getReviewDate() { return reviewDate; }
    public void setReviewDate(LocalDate reviewDate) { this.reviewDate = reviewDate; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public Long getReviewerEmployeeId() { return reviewerEmployeeId; }
    public void setReviewerEmployeeId(Long reviewerEmployeeId) { this.reviewerEmployeeId = reviewerEmployeeId; }
}
