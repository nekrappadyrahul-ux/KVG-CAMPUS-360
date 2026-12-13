package edu.kvgce.campus360.backend.institution.dto;

import edu.kvgce.campus360.backend.institution.entity.RoomType;

public record ClassroomResponse(
        Long id,
        Long collegeId,
        Long campusId,
        String roomCode,
        String buildingName,
        String floorLabel,
        int capacity,
        RoomType roomType,
        boolean active
) {}
