package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.DeliveryStatus;
import edu.kvgce.campus360.backend.communication.entity.NotificationDeliveryLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationDeliveryLogRepository extends JpaRepository<NotificationDeliveryLog, Long> {
    Page<NotificationDeliveryLog> findByDeliveryStatusOrderByAttemptedAtDesc(DeliveryStatus status, Pageable pageable);
    Page<NotificationDeliveryLog> findByOrderByAttemptedAtDesc(Pageable pageable);
}
