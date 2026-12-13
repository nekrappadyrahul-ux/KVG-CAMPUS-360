package edu.kvgce.campus360.backend.staff.dto;

import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(
        @Size(max = 500) String remarks
) {}
