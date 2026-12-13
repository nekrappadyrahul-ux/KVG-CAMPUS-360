package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementRevision;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRevisionRepository extends JpaRepository<AnnouncementRevision, Long> {
    List<AnnouncementRevision> findByAnnouncementIdOrderByRevisionNumberDesc(Long announcementId);
    int countByAnnouncementId(Long announcementId);
}
