package edu.kvgce.campus360.backend.academics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegulationRequest(
        @NotNull Long schemeVersionId,
        @NotBlank @Size(max = 100) String ruleKey,
        @NotBlank String ruleValueJson,
        @Size(max = 500) String description,
        @Size(max = 255) String circularReference
) {}
