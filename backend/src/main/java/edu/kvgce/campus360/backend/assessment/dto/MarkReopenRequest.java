package edu.kvgce.campus360.backend.assessment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MarkReopenRequest(
        @NotBlank @Size(max = 500) String reason
) {}
