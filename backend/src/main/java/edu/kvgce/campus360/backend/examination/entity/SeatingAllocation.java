package edu.kvgce.campus360.backend.examination.entity;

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
import java.time.LocalDate;

@Entity
@Table(name = "seating_allocations")
public class SeatingAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_session_id", nullable = false)
    private ExaminationSession examinationSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_room_id", nullable = false)
    private ExamRoom examRoom;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "seat_number", nullable = false, length = 32)
    private String seatNumber;

    @Column(name = "exam_date", nullable = false)
    private LocalDate examDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_slot", nullable = false, columnDefinition = "ENUM('MORNING','AFTERNOON')")
    private SessionSlot sessionSlot;

    public Long getId() { return id; }
    public ExaminationSession getExaminationSession() { return examinationSession; }
    public void setExaminationSession(ExaminationSession examinationSession) { this.examinationSession = examinationSession; }
    public ExamRoom getExamRoom() { return examRoom; }
    public void setExamRoom(ExamRoom examRoom) { this.examRoom = examRoom; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
    public LocalDate getExamDate() { return examDate; }
    public void setExamDate(LocalDate examDate) { this.examDate = examDate; }
    public SessionSlot getSessionSlot() { return sessionSlot; }
    public void setSessionSlot(SessionSlot sessionSlot) { this.sessionSlot = sessionSlot; }
}
