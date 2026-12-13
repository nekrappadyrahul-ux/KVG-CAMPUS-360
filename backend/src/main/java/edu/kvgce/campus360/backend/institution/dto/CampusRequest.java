package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CampusRequest(
        @NotNull Long collegeId,
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 180) String name,
        @Size(max = 500) String locationDetails
) {}
