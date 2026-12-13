package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.College;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    Page<College> findByActive(boolean active, Pageable pageable);
}
