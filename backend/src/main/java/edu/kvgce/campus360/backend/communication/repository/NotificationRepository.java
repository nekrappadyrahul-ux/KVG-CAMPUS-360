package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientUserId, Pageable pageable);
    Page<Notification> findByRecipientIdAndReadFalseOrderByCreatedAtDesc(Long recipientUserId, Pageable pageable);
    long countByRecipientIdAndReadFalse(Long recipientUserId);
}
