package edu.kvgce.campus360.backend.institution.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OfficeRequest(
        @NotNull Long collegeId,
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 64) String officeType,
        @Email @Size(max = 180) String email,
        @Size(max = 40) String phone
) {}
