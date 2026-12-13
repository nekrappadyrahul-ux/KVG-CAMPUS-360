package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.Grade;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradeRepository extends JpaRepository<Grade, Long> {
    List<Grade> findByStudentIdAndSemesterIdOrderBySubjectIdAscAttemptNumberDesc(Long studentId, Long semesterId);
    List<Grade> findByStudentIdOrderBySemesterIdAscSubjectIdAscAttemptNumberDesc(Long studentId);
    Optional<Grade> findTopByStudentIdAndSemesterIdAndSubjectIdOrderByAttemptNumberDesc(
            Long studentId, Long semesterId, Long subjectId);
}
