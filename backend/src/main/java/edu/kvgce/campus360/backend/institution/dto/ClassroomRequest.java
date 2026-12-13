package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.RoomType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClassroomRequest(
        @NotNull Long collegeId,
        Long campusId,
        @NotBlank @Size(max = 40) String roomCode,
        @Size(max = 120) String buildingName,
        @Size(max = 32) String floorLabel,
        @Min(1) int capacity,
        @NotNull RoomType roomType
) {}
