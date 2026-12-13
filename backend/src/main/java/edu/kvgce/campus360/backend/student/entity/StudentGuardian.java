package edu.kvgce.campus360.backend.student.entity;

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
@Table(name = "student_guardians")
public class StudentGuardian {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guardian_id", nullable = false)
    private Guardian guardian;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('FATHER','MOTHER','GUARDIAN','OTHER')")
    private GuardianRelationship relationship;

    @Column(name = "is_primary", nullable = false)
    private boolean primary = false;

    @Column(name = "can_view_academics", nullable = false)
    private boolean canViewAcademics = true;

    @Column(name = "can_view_fees", nullable = false)
    private boolean canViewFees = true;

    @Column(name = "can_receive_reports", nullable = false)
    private boolean canReceiveReports = true;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Guardian getGuardian() { return guardian; }
    public void setGuardian(Guardian guardian) { this.guardian = guardian; }
    public GuardianRelationship getRelationship() { return relationship; }
    public void setRelationship(GuardianRelationship relationship) { this.relationship = relationship; }
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; }
    public boolean isCanViewAcademics() { return canViewAcademics; }
    public void setCanViewAcademics(boolean canViewAcademics) { this.canViewAcademics = canViewAcademics; }
    public boolean isCanViewFees() { return canViewFees; }
    public void setCanViewFees(boolean canViewFees) { this.canViewFees = canViewFees; }
    public boolean isCanReceiveReports() { return canReceiveReports; }
    public void setCanReceiveReports(boolean canReceiveReports) { this.canReceiveReports = canReceiveReports; }
}
