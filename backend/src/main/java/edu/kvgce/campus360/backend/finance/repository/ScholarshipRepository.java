package edu.kvgce.campus360.backend.finance.repository;

import edu.kvgce.campus360.backend.finance.entity.Scholarship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipRepository extends JpaRepository<Scholarship, Long> {
    List<Scholarship> findByStudentId(Long studentId);
}
