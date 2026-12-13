package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Campus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampusRepository extends JpaRepository<Campus, Long> {
    boolean existsByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
    Page<Campus> findByCollegeId(Long collegeId, Pageable pageable);
    Page<Campus> findByCollegeIdAndActive(Long collegeId, boolean active, Pageable pageable);
}
