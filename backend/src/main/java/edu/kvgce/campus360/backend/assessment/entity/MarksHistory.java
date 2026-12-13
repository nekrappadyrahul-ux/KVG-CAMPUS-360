package edu.kvgce.campus360.backend.assessment.entity;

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
@Table(name = "marks_history")
public class MarksHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mark_id", nullable = false)
    private Mark mark;

    @Column(name = "old_marks", precision = 6, scale = 2)
    private BigDecimal oldMarks;

    @Column(name = "new_marks", precision = 6, scale = 2)
    private BigDecimal newMarks;

    @Column(name = "old_state", length = 32)
    private String oldState;

    @Column(name = "new_state", nullable = false, length = 32)
    private String newState;

    @Column(length = 500)
    private String reason;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Mark getMark() { return mark; }
    public void setMark(Mark mark) { this.mark = mark; }
    public BigDecimal getOldMarks() { return oldMarks; }
    public void setOldMarks(BigDecimal oldMarks) { this.oldMarks = oldMarks; }
    public BigDecimal getNewMarks() { return newMarks; }
    public void setNewMarks(BigDecimal newMarks) { this.newMarks = newMarks; }
    public String getOldState() { return oldState; }
    public void setOldState(String oldState) { this.oldState = oldState; }
    public String getNewState() { return newState; }
    public void setNewState(String newState) { this.newState = newState; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Long getChangedBy() { return changedBy; }
    public void setChangedBy(Long changedBy) { this.changedBy = changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
