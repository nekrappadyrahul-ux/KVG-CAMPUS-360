package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.StudentGuardian;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentGuardianRepository extends JpaRepository<StudentGuardian, Long> {
    List<StudentGuardian> findByStudentId(Long studentId);
    List<StudentGuardian> findByGuardianUserId(Long userId);
    Optional<StudentGuardian> findByStudentIdAndGuardianUserId(Long studentId, Long userId);
    boolean existsByStudentIdAndGuardianId(Long studentId, Long guardianId);
}
