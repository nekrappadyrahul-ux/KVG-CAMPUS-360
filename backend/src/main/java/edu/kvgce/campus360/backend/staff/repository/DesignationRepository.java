package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.Designation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignationRepository extends JpaRepository<Designation, Long> {
    boolean existsByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
    List<Designation> findByCollegeIdOrderByHierarchyRankAsc(Long collegeId);
}
