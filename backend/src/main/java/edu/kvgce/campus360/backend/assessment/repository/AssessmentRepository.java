package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.Assessment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findBySectionIdAndSubjectIdAndSemesterIdOrderByAssessmentDateAscIdAsc(
            Long sectionId, Long subjectId, Long semesterId);
    List<Assessment> findBySectionIdAndSemesterIdOrderByAssessmentDateAscIdAsc(Long sectionId, Long semesterId);
    List<Assessment> findBySubjectIdAndSemesterId(Long subjectId, Long semesterId);
}
