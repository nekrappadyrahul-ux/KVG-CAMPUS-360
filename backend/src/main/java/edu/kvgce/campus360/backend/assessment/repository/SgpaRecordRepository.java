package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.SgpaRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SgpaRecordRepository extends JpaRepository<SgpaRecord, Long> {
    List<SgpaRecord> findByStudentIdOrderBySemesterIdAscCalculatedAtDesc(Long studentId);
    Optional<SgpaRecord> findTopByStudentIdAndSemesterIdOrderByCalculatedAtDescIdDesc(Long studentId, Long semesterId);
}
