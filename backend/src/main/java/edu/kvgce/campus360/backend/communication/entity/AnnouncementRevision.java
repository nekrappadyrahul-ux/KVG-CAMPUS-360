package edu.kvgce.campus360.backend.communication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "announcement_revisions")
public class AnnouncementRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "announcement_id", nullable = false)
    private Announcement announcement;

    @Column(name = "revision_number", nullable = false)
    private int revisionNumber;

    @Column(name = "previous_title", length = 255)
    private String previousTitle;

    @Column(name = "previous_message", columnDefinition = "TEXT")
    private String previousMessage;

    @Column(name = "edited_by", nullable = false)
    private Long editedBy;

    @Column(name = "edited_at", nullable = false)
    private LocalDateTime editedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Announcement getAnnouncement() { return announcement; }
    public void setAnnouncement(Announcement announcement) { this.announcement = announcement; }
    public int getRevisionNumber() { return revisionNumber; }
    public void setRevisionNumber(int revisionNumber) { this.revisionNumber = revisionNumber; }
    public String getPreviousTitle() { return previousTitle; }
    public void setPreviousTitle(String previousTitle) { this.previousTitle = previousTitle; }
    public String getPreviousMessage() { return previousMessage; }
    public void setPreviousMessage(String previousMessage) { this.previousMessage = previousMessage; }
    public Long getEditedBy() { return editedBy; }
    public void setEditedBy(Long editedBy) { this.editedBy = editedBy; }
    public LocalDateTime getEditedAt() { return editedAt; }
}
