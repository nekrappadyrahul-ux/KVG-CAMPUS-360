package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.Invigilator;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvigilatorRepository extends JpaRepository<Invigilator, Long> {
    List<Invigilator> findByExaminationSessionId(Long sessionId);
}
