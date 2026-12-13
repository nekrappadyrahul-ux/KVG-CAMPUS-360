package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.RelationshipType;
import edu.kvgce.campus360.backend.staff.entity.ReportingRelationship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportingRelationshipRepository extends JpaRepository<ReportingRelationship, Long> {
    List<ReportingRelationship> findByEmployeeIdAndActiveTrue(Long employeeId);
    List<ReportingRelationship> findByManagerIdAndActiveTrue(Long managerEmployeeId);
    List<ReportingRelationship> findByEmployeeIdAndRelationshipTypeAndActiveTrue(Long employeeId, RelationshipType relationshipType);
}
