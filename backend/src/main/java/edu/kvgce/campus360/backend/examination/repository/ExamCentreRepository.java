package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.ExamCentre;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamCentreRepository extends JpaRepository<ExamCentre, Long> {
    List<ExamCentre> findByCollegeId(Long collegeId);
}
