package edu.kvgce.campus360.backend.security.dto;

public record AuthTokenResponse(
        String tokenType,
        String accessToken,
        long expiresInSeconds,
        String refreshToken,
        String sessionTokenId,
        UserMeResponse user
) {}
