package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.ExaminationSession;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExaminationSessionRepository extends JpaRepository<ExaminationSession, Long> {
    List<ExaminationSession> findByCollegeIdOrderByStartDateDesc(Long collegeId);
}
