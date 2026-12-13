package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LaboratoryRequest(
        @NotNull Long departmentId,
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 80) String buildingRoom,
        @Min(1) Integer capacity
) {}
