package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchemeVersionRepository extends JpaRepository<SchemeVersion, Long> {
    List<SchemeVersion> findBySchemeIdOrderByEffectiveDateDesc(Long schemeId);
    Optional<SchemeVersion> findBySchemeIdAndVersionCode(Long schemeId, String versionCode);
    boolean existsBySchemeIdAndVersionCode(Long schemeId, String versionCode);
}
