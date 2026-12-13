package edu.kvgce.campus360.backend.vtuengine.repository;

import edu.kvgce.campus360.backend.vtuengine.entity.BacklogRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BacklogRecordRepository extends JpaRepository<BacklogRecord, Long> {
    List<BacklogRecord> findByStudentIdOrderBySemesterIdAscSubjectIdAsc(Long studentId);
    List<BacklogRecord> findByStudentIdAndClearedFalse(Long studentId);
    Optional<BacklogRecord> findByStudentIdAndSubjectIdAndSemesterId(Long studentId, Long subjectId, Long semesterId);
}
