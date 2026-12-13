package edu.kvgce.campus360.backend.audit.controller;

import edu.kvgce.campus360.backend.audit.entity.AuditLog;
import edu.kvgce.campus360.backend.audit.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    public AuditController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @PreAuthorize("@perm.has('AUDIT_READ')")
    public Page<AuditLog> listAuditLogs(@PageableDefault(size = 50) Pageable pageable) {
        return auditLogRepository.findByOrderByOccurredAtDesc(pageable);
    }
}
