package edu.kvgce.campus360.backend.communication.dto;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementCategory;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementPriority;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementStatus;
import java.time.LocalDateTime;

public record AnnouncementResponse(
        Long id,
        Long collegeId,
        String title,
        String message,
        String description,
        AnnouncementCategory category,
        AnnouncementPriority priority,
        AnnouncementStatus status,
        boolean pinned,
        boolean acknowledgementRequired,
        LocalDateTime publishAt,
        LocalDateTime expiresAt,
        Long authorUserId,
        String authorUsername,
        int recipientCount,
        LocalDateTime readAt,
        LocalDateTime acknowledgedAt
) {}
