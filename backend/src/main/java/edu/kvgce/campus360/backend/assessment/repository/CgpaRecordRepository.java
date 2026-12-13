package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.CgpaRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CgpaRecordRepository extends JpaRepository<CgpaRecord, Long> {
    List<CgpaRecord> findByStudentIdOrderByCalculatedAtDescIdDesc(Long studentId);
    Optional<CgpaRecord> findTopByStudentIdOrderByCalculatedAtDescIdDesc(Long studentId);
}
