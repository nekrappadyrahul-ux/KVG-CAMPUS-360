package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.config.SecurityProperties;
import edu.kvgce.campus360.backend.security.entity.RefreshToken;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecurityProperties securityProperties;
    private final AuditService auditService;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            SecurityProperties securityProperties,
            AuditService auditService
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.securityProperties = securityProperties;
        this.auditService = auditService;
    }

    public record IssuedRefreshToken(String rawToken, RefreshToken entity) {}

    @Transactional
    public IssuedRefreshToken issueNewFamily(User user, String ipAddress, String userAgent) {
        return createToken(user, UUID.randomUUID().toString(), ipAddress, userAgent);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public IssuedRefreshToken rotate(String rawRefreshToken, String ipAddress, String userAgent) {
        String hash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid"));

        LocalDateTime now = LocalDateTime.now();
        if (existing.isRevoked()) {
            // Token reuse detected -> revoke entire token family immediately
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            auditService.record(
                    existing.getUser().getId(),
                    existing.getUser().getUsername(),
                    "REFRESH_TOKEN_REUSE_DETECTED",
                    "RefreshToken",
                    String.valueOf(existing.getId()),
                    null,
                    null,
                    "Revoked refresh token family due to suspected token replay",
                    "SECURITY_ALERT",
                    null,
                    ipAddress,
                    existing.getFamilyId()
            );
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REVOKED", "Session revoked due to token reuse detection");
        }

        if (existing.isExpired()) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "Refresh token has expired");
        }

        IssuedRefreshToken next = createToken(existing.getUser(), existing.getFamilyId(), ipAddress, userAgent);
        existing.setRevokedAt(now);
        existing.setReplacedByTokenId(next.entity().getId());
        refreshTokenRepository.save(existing);
        return next;
    }

    @Transactional
    public void revokeToken(String rawRefreshToken) {
        String hash = sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.revokeAllForUser(userId, LocalDateTime.now());
    }

    private IssuedRefreshToken createToken(User user, String familyId, String ipAddress, String userAgent) {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(sha256Hex(raw));
        entity.setFamilyId(familyId);
        entity.setExpiresAt(LocalDateTime.now().plusNanos(securityProperties.getJwt().getRefreshExpirationMs() * 1_000_000L));
        entity.setIpAddress(ipAddress);
        entity.setUserAgent(truncate(userAgent, 500));
        RefreshToken saved = refreshTokenRepository.save(entity);
        return new IssuedRefreshToken(raw, saved);
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String truncate(String val, int maxLen) {
        if (val == null) {
            return null;
        }
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
