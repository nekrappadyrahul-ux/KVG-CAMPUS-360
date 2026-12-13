package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Programme;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgrammeRepository extends JpaRepository<Programme, Long> {
    boolean existsByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
    Page<Programme> findByCollegeId(Long collegeId, Pageable pageable);
    Page<Programme> findByDepartmentId(Long departmentId, Pageable pageable);
    Page<Programme> findByCollegeIdAndActive(Long collegeId, boolean active, Pageable pageable);
}
