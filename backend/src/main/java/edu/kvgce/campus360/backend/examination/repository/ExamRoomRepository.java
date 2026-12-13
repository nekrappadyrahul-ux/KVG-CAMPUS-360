package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.ExamRoom;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRoomRepository extends JpaRepository<ExamRoom, Long> {
    List<ExamRoom> findByExamCentreId(Long examCentreId);
}
