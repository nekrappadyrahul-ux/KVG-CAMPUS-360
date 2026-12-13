package edu.kvgce.campus360.backend.reporting.repository;

import edu.kvgce.campus360.backend.reporting.entity.ReportCardVersion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportCardVersionRepository extends JpaRepository<ReportCardVersion, Long> {
    List<ReportCardVersion> findByReportCardIdOrderByVersionNumberDesc(Long reportCardId);
}
