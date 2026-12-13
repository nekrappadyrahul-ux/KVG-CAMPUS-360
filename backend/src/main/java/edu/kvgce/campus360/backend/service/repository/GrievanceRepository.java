package edu.kvgce.campus360.backend.service.repository;

import edu.kvgce.campus360.backend.service.entity.Grievance;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GrievanceRepository extends JpaRepository<Grievance, Long> {
    Optional<Grievance> findByServiceRequestId(Long serviceRequestId);
}
