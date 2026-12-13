package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.GuardianRelationship;

public record GuardianResponse(
        Long linkId,
        Long studentId,
        Long guardianId,
        Long userId,
        String fullName,
        String phone,
        String whatsappNumber,
        String email,
        GuardianRelationship relationship,
        boolean primary,
        boolean canViewAcademics,
        boolean canViewFees,
        boolean canReceiveReports,
        boolean verified,
        boolean communicationConsent
) {}
