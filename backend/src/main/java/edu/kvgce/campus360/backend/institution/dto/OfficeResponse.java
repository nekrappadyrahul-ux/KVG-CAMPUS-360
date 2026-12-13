package edu.kvgce.campus360.backend.institution.dto;

public record OfficeResponse(
        Long id,
        Long collegeId,
        String code,
        String name,
        String officeType,
        String email,
        String phone,
        boolean active
) {}
