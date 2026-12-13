package edu.kvgce.campus360.backend.institution.dto;

public record CampusResponse(
        Long id,
        Long collegeId,
        String code,
        String name,
        String locationDetails,
        boolean active
) {}
