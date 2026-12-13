package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.ExaminationAttendance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExaminationAttendanceRepository extends JpaRepository<ExaminationAttendance, Long> {
    List<ExaminationAttendance> findByExaminationSessionId(Long sessionId);
}
