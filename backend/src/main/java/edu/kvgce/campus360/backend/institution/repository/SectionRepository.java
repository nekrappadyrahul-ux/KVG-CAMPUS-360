package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Section;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SectionRepository extends JpaRepository<Section, Long> {
    boolean existsByDepartmentIdAndProgrammeIdAndAcademicYearIdAndSemesterNumberAndSectionCodeIgnoreCase(
            Long departmentId, Long programmeId, Long academicYearId, int semesterNumber, String sectionCode);
    Page<Section> findByDepartmentId(Long departmentId, Pageable pageable);
    Page<Section> findByProgrammeIdAndAcademicYearId(Long programmeId, Long academicYearId, Pageable pageable);
}
