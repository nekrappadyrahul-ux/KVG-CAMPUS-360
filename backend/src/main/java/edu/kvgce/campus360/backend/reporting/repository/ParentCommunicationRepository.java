package edu.kvgce.campus360.backend.reporting.repository;

import edu.kvgce.campus360.backend.reporting.entity.ParentCommunication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParentCommunicationRepository extends JpaRepository<ParentCommunication, Long> {
    List<ParentCommunication> findByStudentIdOrderBySentAtDesc(Long studentId);
}
