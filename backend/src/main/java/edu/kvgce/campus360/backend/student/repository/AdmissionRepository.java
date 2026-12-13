package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.Admission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    boolean existsByApplicationNumberIgnoreCase(String applicationNumber);
    Page<Admission> findByCollegeId(Long collegeId, Pageable pageable);
}
