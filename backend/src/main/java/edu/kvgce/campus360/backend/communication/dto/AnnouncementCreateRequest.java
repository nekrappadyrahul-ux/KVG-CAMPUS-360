package edu.kvgce.campus360.backend.communication.dto;

import edu.kvgce.campus360.backend.communication.entity.AnnouncementCategory;
import edu.kvgce.campus360.backend.communication.entity.AnnouncementPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record AnnouncementCreateRequest(
        @NotNull Long collegeId,
        @NotBlank @Size(max = 255) String title,
        @NotBlank String message,
        String description,
        @NotNull AnnouncementCategory category,
        @NotNull AnnouncementPriority priority,
        boolean pinned,
        boolean acknowledgementRequired,
        LocalDateTime publishAt,
        LocalDateTime expiresAt,
        boolean publishImmediately,
        boolean sendEmailNotification,
        @NotEmpty @Valid List<AudienceTargetRequest> targets
) {}
