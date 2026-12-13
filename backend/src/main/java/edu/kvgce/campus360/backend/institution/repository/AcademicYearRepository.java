package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    boolean existsByCollegeIdAndYearLabelIgnoreCase(Long collegeId, String yearLabel);
    Page<AcademicYear> findByCollegeIdOrderByStartDateDesc(Long collegeId, Pageable pageable);
    List<AcademicYear> findByCollegeIdAndCurrentTrue(Long collegeId);
}
