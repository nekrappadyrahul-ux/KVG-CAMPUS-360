package edu.kvgce.campus360.backend.institution.dto;

public record CollegeResponse(
        Long id,
        String code,
        String name,
        String shortName,
        String affiliatedUniversity,
        String addressLine,
        String city,
        String district,
        String state,
        String postalCode,
        String email,
        String phone,
        String website,
        boolean active
) {}
