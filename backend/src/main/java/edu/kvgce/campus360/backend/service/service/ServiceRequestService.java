package edu.kvgce.campus360.backend.service.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.service.entity.Grievance;
import edu.kvgce.campus360.backend.service.entity.Grievance.GrievanceType;
import edu.kvgce.campus360.backend.service.entity.ServiceRequest;
import edu.kvgce.campus360.backend.service.entity.ServiceRequest.RequestStatus;
import edu.kvgce.campus360.backend.service.repository.GrievanceRepository;
import edu.kvgce.campus360.backend.service.repository.ServiceRequestRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceRequestService {

    private final ServiceRequestRepository requestRepository;
    private final GrievanceRepository grievanceRepository;
    private final UserRepository userRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public ServiceRequestService(
            ServiceRequestRepository requestRepository,
            GrievanceRepository grievanceRepository,
            UserRepository userRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService) {
        this.requestRepository = requestRepository;
        this.grievanceRepository = grievanceRepository;
        this.userRepository = userRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    public record CreateTicketRequest(
            Long targetOfficeId, Long targetDepartmentId, String category,
            String subject, String description, boolean sensitive, GrievanceType grievanceType) {}

    public record TicketResponse(
            Long id, String ticketNumber, Long requesterUserId, String category,
            String subject, String description, boolean sensitive, GrievanceType grievanceType,
            RequestStatus status, Long assignedToUserId, LocalDateTime createdAt) {}

    @Transactional
    public TicketResponse submit(CreateTicketRequest req) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        User requester = userRepository.findById(actor.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));

        ServiceRequest sr = new ServiceRequest();
        sr.setTicketNumber("SR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        sr.setRequester(requester);
        sr.setTargetOfficeId(req.targetOfficeId());
        sr.setTargetDepartmentId(req.targetDepartmentId());
        sr.setCategory(req.category().trim());
        sr.setSubject(req.subject().trim());
        sr.setDescription(req.description().trim());
        sr.setSensitive(req.sensitive() || req.grievanceType() != null);
        sr.setStatus(RequestStatus.SUBMITTED);
        ServiceRequest saved = requestRepository.save(sr);

        Grievance g = null;
        if (req.grievanceType() != null) {
            g = new Grievance();
            g.setServiceRequest(saved);
            g.setGrievanceType(req.grievanceType());
            g.setRestrictedAccess(true);
            g = grievanceRepository.save(g);
        }

        auditService.record(actor.getUserId(), actor.getUsername(), "SERVICE_REQUEST_SUBMITTED",
                "service_requests", saved.getId().toString(), null,
                "\"" + saved.getTicketNumber() + "\"", "Submitted service request", "APPROVED",
                actor.getUserId(), null, null);
        return toResponse(saved, g);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> myRequests() {
        Long userId = scopeSecurityService.requireCurrentUser().getUserId();
        return requestRepository.findByRequesterIdOrderByCreatedAtDesc(userId).stream()
                .map(sr -> toResponse(sr, grievanceRepository.findByServiceRequestId(sr.getId()).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        ServiceRequest sr = requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND", "Service request not found"));
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        boolean isRequester = sr.getRequester().getId().equals(actor.getUserId());
        boolean isAssignee = actor.getUserId().equals(sr.getAssignedToUserId());
        boolean isHandler = scopeSecurityService.has("SERVICE_REQUEST_HANDLE")
                || scopeSecurityService.hasRole("PRINCIPAL")
                || scopeSecurityService.hasRole("SUPER_ADMIN");
        if (!isRequester && !isAssignee && !isHandler) {
            throw new AccessDeniedException("Not authorized to view this service request/grievance.");
        }
        return toResponse(sr, grievanceRepository.findByServiceRequestId(sr.getId()).orElse(null));
    }

    @Transactional
    public TicketResponse updateStatus(Long id, RequestStatus newStatus, Long assignToUserId) {
        ServiceRequest sr = requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND", "Service request not found"));
        String oldStatus = sr.getStatus().name();
        if (assignToUserId != null) {
            sr.setAssignedToUserId(assignToUserId);
        }
        sr.setStatus(newStatus);
        sr.setUpdatedAt(LocalDateTime.now());
        ServiceRequest saved = requestRepository.save(sr);

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), "SERVICE_REQUEST_STATUS_UPDATED",
                "service_requests", saved.getId().toString(),
                "\"" + oldStatus + "\"", "\"" + newStatus.name() + "\"",
                "Updated service request status", "APPROVED", actor.getUserId(), null, null);
        return toResponse(saved, grievanceRepository.findByServiceRequestId(saved.getId()).orElse(null));
    }

    private TicketResponse toResponse(ServiceRequest sr, Grievance g) {
        return new TicketResponse(
                sr.getId(), sr.getTicketNumber(), sr.getRequester().getId(), sr.getCategory(),
                sr.getSubject(), sr.getDescription(), sr.isSensitive(),
                g != null ? g.getGrievanceType() : null,
                sr.getStatus(), sr.getAssignedToUserId(), sr.getCreatedAt());
    }
}
