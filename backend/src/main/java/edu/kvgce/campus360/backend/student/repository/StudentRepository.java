package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.entity.StudentStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByAdmissionNumberIgnoreCase(String admissionNumber);
    boolean existsByUsnIgnoreCase(String usn);
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByUsnIgnoreCase(String usn);

    @Query("""
            SELECT s FROM Student s
            WHERE s.college.id = :collegeId
              AND (:departmentId IS NULL OR s.department.id = :departmentId)
              AND (:semester IS NULL OR s.currentSemester = :semester)
              AND (:sectionId IS NULL OR s.currentSection.id = :sectionId)
              AND (:status IS NULL OR s.studentStatus = :status)
              AND (:query IS NULL OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(s.admissionNumber) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR (s.usn IS NOT NULL AND LOWER(s.usn) LIKE LOWER(CONCAT('%', :query, '%'))))
            """)
    Page<Student> searchStudents(
            @Param("collegeId") Long collegeId,
            @Param("departmentId") Long departmentId,
            @Param("semester") Integer semester,
            @Param("sectionId") Long sectionId,
            @Param("status") StudentStatus status,
            @Param("query") String query,
            Pageable pageable
    );
}
