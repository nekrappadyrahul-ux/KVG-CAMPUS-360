package edu.kvgce.campus360.backend.finance.repository;

import edu.kvgce.campus360.backend.finance.entity.FeeStructure;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByCollegeIdAndAcademicYearIdAndActiveTrue(Long collegeId, Long academicYearId);
}
