package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.GuardianRelationship;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GuardianLinkRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Size(max = 30) String phone,
        @Size(max = 30) String whatsappNumber,
        @Email @Size(max = 180) String email,
        @NotNull GuardianRelationship relationship,
        boolean primary,
        boolean canViewAcademics,
        boolean canViewFees,
        boolean canReceiveReports,
        boolean communicationConsent,
        boolean verified,
        boolean createParentAccount,
        @Size(max = 100) String username,
        @Size(min = 12, max = 128) String initialPassword
) {}
