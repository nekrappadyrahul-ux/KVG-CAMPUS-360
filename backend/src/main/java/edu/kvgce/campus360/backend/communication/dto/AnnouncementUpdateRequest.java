package edu.kvgce.campus360.backend.communication.dto;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementCategory;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AnnouncementUpdateRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank String message,
        String description,
        @NotNull AnnouncementCategory category,
        @NotNull AnnouncementPriority priority,
        boolean pinned,
        LocalDateTime expiresAt
) {}
