package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Office;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeRepository extends JpaRepository<Office, Long> {
    boolean existsByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
    Page<Office> findByCollegeId(Long collegeId, Pageable pageable);
}
