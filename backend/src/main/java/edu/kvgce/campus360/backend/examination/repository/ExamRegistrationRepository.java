package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.ExamRegistration;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRegistrationRepository extends JpaRepository<ExamRegistration, Long> {
    List<ExamRegistration> findByExaminationSessionIdAndStudentId(Long sessionId, Long studentId);
    List<ExamRegistration> findByExaminationSessionId(Long sessionId);
}
