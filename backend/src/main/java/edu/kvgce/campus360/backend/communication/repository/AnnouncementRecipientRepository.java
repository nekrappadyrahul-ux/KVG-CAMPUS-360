package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementRecipient;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRecipientRepository extends JpaRepository<AnnouncementRecipient, Long> {
    Optional<AnnouncementRecipient> findByAnnouncementIdAndUserId(Long announcementId, Long userId);
    long countByAnnouncementId(Long announcementId);

    @Query("""
            SELECT ar FROM AnnouncementRecipient ar
            JOIN FETCH ar.announcement a
            WHERE ar.user.id = :userId
              AND a.status = :status
            ORDER BY a.pinned DESC, a.publishAt DESC, a.id DESC
            """)
    Page<AnnouncementRecipient> findFeedForUser(
            @Param("userId") Long userId,
            @Param("status") AnnouncementStatus status,
            Pageable pageable
    );
}
