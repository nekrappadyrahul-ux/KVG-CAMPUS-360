package edu.kvgce.campus360.backend.service.repository;

import edu.kvgce.campus360.backend.service.entity.ServiceRequest;
import edu.kvgce.campus360.backend.service.entity.ServiceRequest.RequestStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    List<ServiceRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterUserId);
    long countByStatusNotIn(List<RequestStatus> closedStatuses);
}
