package edu.kvgce.campus360.backend.communication.controller;

import edu.kvgce.campus360.backend.communication.dto.NotificationResponse;
import edu.kvgce.campus360.backend.communication.entity.NotificationDeliveryLog;
import edu.kvgce.campus360.backend.communication.repository.NotificationDeliveryLogRepository;
import edu.kvgce.campus360.backend.communication.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationDeliveryLogRepository deliveryLogRepository;

    public NotificationController(
            NotificationService notificationService,
            NotificationDeliveryLogRepository deliveryLogRepository
    ) {
        this.notificationService = notificationService;
        this.deliveryLogRepository = deliveryLogRepository;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Page<NotificationResponse> myNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return notificationService.myNotifications(unreadOnly, pageable);
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markAsRead(id);
    }

    @GetMapping("/delivery-logs")
    @PreAuthorize("@perm.has('AUDIT_READ') or @perm.has('PLATFORM_MANAGE')")
    public Page<NotificationDeliveryLog> deliveryLogs(@PageableDefault(size = 50) Pageable pageable) {
        return deliveryLogRepository.findByOrderByAttemptedAtDesc(pageable);
    }
}
