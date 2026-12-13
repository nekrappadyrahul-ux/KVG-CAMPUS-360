package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    boolean existsByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
    Page<Department> findByCollegeId(Long collegeId, Pageable pageable);
    Page<Department> findByCollegeIdAndActive(Long collegeId, boolean active, Pageable pageable);
}
