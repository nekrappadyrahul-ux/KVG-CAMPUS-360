package edu.kvgce.campus360.backend.security.dto;

import edu.kvgce.campus360.backend.security.entity.ClientType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoginRequest(
        @NotBlank(message = "Username or email is required")
        String identifier,
        @NotBlank(message = "Password is required")
        String password,
        @NotNull(message = "Client type is required")
        ClientType clientType
) {}
