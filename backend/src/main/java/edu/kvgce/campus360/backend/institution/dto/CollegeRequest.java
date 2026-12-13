package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CollegeRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 64) String shortName,
        @Size(max = 255) String affiliatedUniversity,
        @Size(max = 500) String addressLine,
        @Size(max = 100) String city,
        @Size(max = 100) String district,
        @Size(max = 100) String state,
        @Size(max = 20) String postalCode,
        @Email @Size(max = 180) String email,
        @Size(max = 40) String phone,
        @Size(max = 255) String website
) {}
