package edu.kvgce.campus360.backend.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "book_returns")
public class BookReturn {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_issue_id", nullable = false, unique = true)
    private BookIssue bookIssue;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Column(name = "received_by", nullable = false)
    private Long receivedBy;

    @Column(name = "condition_notes", length = 255)
    private String conditionNotes;

    public Long getId() { return id; }
    public BookIssue getBookIssue() { return bookIssue; }
    public void setBookIssue(BookIssue bookIssue) { this.bookIssue = bookIssue; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public Long getReceivedBy() { return receivedBy; }
    public void setReceivedBy(Long receivedBy) { this.receivedBy = receivedBy; }
    public String getConditionNotes() { return conditionNotes; }
    public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
}
