package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.MarksHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarksHistoryRepository extends JpaRepository<MarksHistory, Long> {
    List<MarksHistory> findByMarkIdOrderByChangedAtDescIdDesc(Long markId);
}
