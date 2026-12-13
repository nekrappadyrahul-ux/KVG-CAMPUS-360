package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.SubjectAllocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectAllocationRepository extends JpaRepository<SubjectAllocation, Long> {
    boolean existsBySubjectIdAndSectionIdAndAcademicYearIdAndEmployeeUserIdAndActiveTrue(
            Long subjectId, Long sectionId, Long academicYearId, Long userId);
    List<SubjectAllocation> findByEmployeeIdAndActiveTrue(Long employeeId);
    List<SubjectAllocation> findBySectionIdAndActiveTrue(Long sectionId);
}
