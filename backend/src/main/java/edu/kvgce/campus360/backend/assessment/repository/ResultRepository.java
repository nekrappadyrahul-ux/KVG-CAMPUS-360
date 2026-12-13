package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.Result;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResultRepository extends JpaRepository<Result, Long> {
    List<Result> findByStudentIdAndSemesterIdOrderByResultVersionDesc(Long studentId, Long semesterId);
    Optional<Result> findTopByStudentIdAndSemesterIdOrderByResultVersionDesc(Long studentId, Long semesterId);
    List<Result> findByStudentIdOrderBySemesterIdAscResultVersionDesc(Long studentId);
}
