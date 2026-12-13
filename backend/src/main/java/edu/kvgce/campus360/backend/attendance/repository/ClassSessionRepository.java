package edu.kvgce.campus360.backend.attendance.repository;

import edu.kvgce.campus360.backend.attendance.entity.ClassSession;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {
    List<ClassSession> findBySectionIdAndSubjectIdOrderBySessionDateDescStartTimeDesc(Long sectionId, Long subjectId);
}
