package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.AssessmentComponent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent, Long> {
    List<AssessmentComponent> findByAssessmentId(Long assessmentId);
}
