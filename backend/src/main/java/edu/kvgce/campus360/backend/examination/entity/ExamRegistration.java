package edu.kvgce.campus360.backend.examination.entity;

import edu.kvgce.campus360.backend.academics.entity.Subject;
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

@Entity
@Table(name = "exam_registrations")
public class ExamRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_session_id", nullable = false)
    private ExaminationSession examinationSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_type", nullable = false,
            columnDefinition = "ENUM('REGULAR','BACKLOG','REVALUATION','PHOTOCOPY','CHALLENGE_VALUATION')")
    private ExamRegistrationType registrationType = ExamRegistrationType.REGULAR;

    @Column(name = "fee_paid", nullable = false)
    private boolean feePaid = false;

    @Column(nullable = false)
    private boolean eligible = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('APPLIED','APPROVED','REJECTED','HALL_TICKET_ISSUED')")
    private ExamRegistrationStatus status = ExamRegistrationStatus.APPLIED;

    public Long getId() { return id; }
    public ExaminationSession getExaminationSession() { return examinationSession; }
    public void setExaminationSession(ExaminationSession examinationSession) { this.examinationSession = examinationSession; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public ExamRegistrationType getRegistrationType() { return registrationType; }
    public void setRegistrationType(ExamRegistrationType registrationType) { this.registrationType = registrationType; }
    public boolean isFeePaid() { return feePaid; }
    public void setFeePaid(boolean feePaid) { this.feePaid = feePaid; }
    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }
    public ExamRegistrationStatus getStatus() { return status; }
    public void setStatus(ExamRegistrationStatus status) { this.status = status; }
}
