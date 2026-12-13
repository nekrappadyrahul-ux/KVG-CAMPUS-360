package edu.kvgce.campus360.backend.reporting.repository;

import edu.kvgce.campus360.backend.reporting.entity.ReportDocument;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportDocumentRepository extends JpaRepository<ReportDocument, Long> {
    Optional<ReportDocument> findByReportCardVersionId(Long reportCardVersionId);
}
