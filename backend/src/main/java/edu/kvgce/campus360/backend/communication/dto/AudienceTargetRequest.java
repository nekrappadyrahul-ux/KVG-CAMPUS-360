package edu.kvgce.campus360.backend.communication.dto;

import edu.kvgce.campus360.backend.communication.entity.AudienceType;
import jakarta.validation.constraints.NotNull;

public record AudienceTargetRequest(
        @NotNull AudienceType audienceType,
        Long departmentId,
        Long academicYearId,
        Integer semesterNumber,
        Long sectionId,
        Long targetUserId,
        boolean includeParents
) {}
