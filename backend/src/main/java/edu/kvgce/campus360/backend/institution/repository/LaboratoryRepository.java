package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Laboratory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LaboratoryRepository extends JpaRepository<Laboratory, Long> {
    boolean existsByDepartmentIdAndCodeIgnoreCase(Long departmentId, String code);
    Page<Laboratory> findByDepartmentId(Long departmentId, Pageable pageable);
}
