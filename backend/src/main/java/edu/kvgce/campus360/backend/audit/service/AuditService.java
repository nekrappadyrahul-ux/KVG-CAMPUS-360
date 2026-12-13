package edu.kvgce.campus360.backend.audit.service;

import edu.kvgce.campus360.backend.audit.entity.AuditLog;
import edu.kvgce.campus360.backend.audit.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(
            Long actorUserId,
            String actorUsername,
            String actionType,
            String entityType,
            String entityId,
            String previousValueJson,
            String newValueJson,
            String reason,
            String approvalStatus,
            Long approvingAuthorityUserId,
            String ipAddress,
            String sessionId
    ) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setActorUsername(actorUsername);
        entry.setActionType(actionType);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setPreviousValueJson(previousValueJson);
        entry.setNewValueJson(newValueJson);
        entry.setReason(reason);
        entry.setApprovalStatus(approvalStatus);
        entry.setApprovingAuthorityUserId(approvingAuthorityUserId);
        entry.setIpAddress(ipAddress);
        entry.setSessionId(sessionId);
        auditLogRepository.save(entry);
    }
}
