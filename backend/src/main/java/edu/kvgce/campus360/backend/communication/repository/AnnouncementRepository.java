package edu.kvgce.campus360.backend.communication.repository;

import edu.kvgce.campus360.backend.communication.entity.Announcement;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    Page<Announcement> findByCollegeIdAndStatusOrderByPinnedDescPublishAtDesc(Long collegeId, AnnouncementStatus status, Pageable pageable);
    List<Announcement> findByAuthorIdOrderByCreatedAtDesc(Long authorUserId);
}
