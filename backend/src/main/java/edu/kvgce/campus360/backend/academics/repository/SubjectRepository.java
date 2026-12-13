package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.Subject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    boolean existsByProgrammeIdAndSemesterNumberAndSubjectCodeIgnoreCase(Long programmeId, int semesterNumber, String subjectCode);
    List<Subject> findByProgrammeIdAndSemesterNumberAndActiveTrue(Long programmeId, int semesterNumber);
}
