package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.Mark;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarkRepository extends JpaRepository<Mark, Long> {
    Optional<Mark> findByAssessmentIdAndStudentId(Long assessmentId, Long studentId);
    List<Mark> findByAssessmentIdOrderByStudentIdAsc(Long assessmentId);
    List<Mark> findByStudentIdOrderByAssessmentIdAsc(Long studentId);
}
