package edu.kvgce.campus360.backend.communication.dto;

import edu.kvgce.campus360.backend.communication.entity.NotificationChannel;
import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String title,
        String body,
        NotificationChannel channel,
        String referenceType,
        Long referenceId,
        boolean read,
        LocalDateTime readAt,
        LocalDateTime createdAt
) {}
