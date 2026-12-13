package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Semester;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    boolean existsByAcademicYearIdAndProgrammeIdAndSemesterNumber(Long academicYearId, Long programmeId, int semesterNumber);
    Page<Semester> findByProgrammeId(Long programmeId, Pageable pageable);
    Page<Semester> findByAcademicYearId(Long academicYearId, Pageable pageable);
}
