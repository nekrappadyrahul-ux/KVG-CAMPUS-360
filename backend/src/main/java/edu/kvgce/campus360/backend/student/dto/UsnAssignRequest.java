package edu.kvgce.campus360.backend.student.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsnAssignRequest(
        @NotBlank @Size(max = 32) String usn
) {}
