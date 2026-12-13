package edu.kvgce.campus360.backend.assessment.repository;

import edu.kvgce.campus360.backend.assessment.entity.GradeScale;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradeScaleRepository extends JpaRepository<GradeScale, Long> {
    List<GradeScale> findBySchemeVersionIdOrderByMinPercentDesc(Long schemeVersionId);
    Optional<GradeScale> findBySchemeVersionIdAndGradeLetter(Long schemeVersionId, String gradeLetter);
}
