package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.StudentStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentStatusHistoryRepository extends JpaRepository<StudentStatusHistory, Long> {
    List<StudentStatusHistory> findByStudentIdOrderByChangedAtDescIdDesc(Long studentId);
}
