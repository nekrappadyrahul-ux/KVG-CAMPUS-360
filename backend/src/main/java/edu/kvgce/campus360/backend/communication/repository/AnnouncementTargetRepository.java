package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementTarget;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementTargetRepository extends JpaRepository<AnnouncementTarget, Long> {
    List<AnnouncementTarget> findByAnnouncementId(Long announcementId);
}
