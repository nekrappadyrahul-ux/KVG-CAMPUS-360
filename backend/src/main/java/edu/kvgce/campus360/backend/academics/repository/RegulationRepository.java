package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.Regulation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegulationRepository extends JpaRepository<Regulation, Long> {
    List<Regulation> findBySchemeVersionId(Long schemeVersionId);
    Optional<Regulation> findBySchemeVersionIdAndRuleKey(Long schemeVersionId, String ruleKey);
    boolean existsBySchemeVersionIdAndRuleKey(Long schemeVersionId, String ruleKey);
}
