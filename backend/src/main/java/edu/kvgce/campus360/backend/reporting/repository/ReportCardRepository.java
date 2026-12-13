package edu.kvgce.campus360.backend.reporting.repository;

import edu.kvgce.campus360.backend.reporting.entity.ReportCard;
import edu.kvgce.campus360.backend.reporting.entity.ReportType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportCardRepository extends JpaRepository<ReportCard, Long> {
    Optional<ReportCard> findByStudentIdAndSemesterIdAndReportType(
            Long studentId, Long semesterId, ReportType reportType);
    List<ReportCard> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
