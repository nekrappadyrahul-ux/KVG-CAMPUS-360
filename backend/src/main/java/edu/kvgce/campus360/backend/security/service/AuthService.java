package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.config.SecurityProperties;
import edu.kvgce.campus360.backend.security.dto.AuthTokenResponse;
import edu.kvgce.campus360.backend.security.dto.ChangePasswordRequest;
import edu.kvgce.campus360.backend.security.dto.LoginRequest;
import edu.kvgce.campus360.backend.security.dto.LogoutRequest;
import edu.kvgce.campus360.backend.security.dto.RefreshRequest;
import edu.kvgce.campus360.backend.security.dto.UserMeResponse;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.LoginSession;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.LoginSessionRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final LoginSessionRepository loginSessionRepository;
    private final CustomUserDetailsService userDetailsService;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties securityProperties;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            LoginSessionRepository loginSessionRepository,
            CustomUserDetailsService userDetailsService,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            PasswordEncoder passwordEncoder,
            SecurityProperties securityProperties,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.loginSessionRepository = loginSessionRepository;
        this.userDetailsService = userDetailsService;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
        this.securityProperties = securityProperties;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthTokenResponse login(LoginRequest request, String ipAddress, String userAgent) {
        User user = userRepository.findByUsernameIgnoreCase(request.identifier().trim())
                .or(() -> userRepository.findByEmailIgnoreCase(request.identifier().trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password"));

        LocalDateTime now = LocalDateTime.now();
        if (user.getAccountStatus() == AccountStatus.SUSPENDED || user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "Account is inactive or suspended");
        }

        if (user.getAccountStatus() == AccountStatus.LOCKED) {
            if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
                throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "Account is temporarily locked due to failed login attempts");
            }
            // Lock duration expired; allow attempt
            user.setAccountStatus(AccountStatus.ACTIVE);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= securityProperties.getMaxFailedLoginAttempts()) {
                user.setAccountStatus(AccountStatus.LOCKED);
                user.setLockedUntil(now.plusMinutes(securityProperties.getLockoutDurationMinutes()));
            }
            userRepository.save(user);
            auditService.record(
                    user.getId(),
                    user.getUsername(),
                    "LOGIN_FAILED",
                    "User",
                    String.valueOf(user.getId()),
                    null,
                    null,
                    "Failed login attempt #" + attempts,
                    null,
                    null,
                    ipAddress,
                    null
            );
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        String sessionTokenId = UUID.randomUUID().toString();
        LoginSession session = new LoginSession();
        session.setUser(user);
        session.setSessionTokenId(sessionTokenId);
        session.setClientType(request.clientType());
        session.setIpAddress(ipAddress);
        session.setUserAgent(userAgent != null && userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent);
        loginSessionRepository.save(session);

        AuthenticatedUser principal = userDetailsService.loadUserById(user.getId());
        String accessToken = jwtTokenService.generateAccessToken(principal, sessionTokenId);
        RefreshTokenService.IssuedRefreshToken refresh = refreshTokenService.issueNewFamily(user, ipAddress, userAgent);

        auditService.record(
                user.getId(),
                user.getUsername(),
                "LOGIN_SUCCESS",
                "LoginSession",
                sessionTokenId,
                null,
                null,
                "Authenticated via " + request.clientType(),
                null,
                null,
                ipAddress,
                sessionTokenId
        );

        return new AuthTokenResponse(
                "Bearer",
                accessToken,
                jwtTokenService.getAccessExpirationSeconds(),
                refresh.rawToken(),
                sessionTokenId,
                toUserMe(principal)
        );
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthTokenResponse refresh(RefreshRequest request, String ipAddress, String userAgent) {
        RefreshTokenService.IssuedRefreshToken rotated = refreshTokenService.rotate(request.refreshToken(), ipAddress, userAgent);
        AuthenticatedUser principal = userDetailsService.loadUserById(rotated.entity().getUser().getId());
        if (!principal.isEnabled() || !principal.isAccountNonLocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", "Account cannot refresh token while inactive or locked");
        }
        String sessionId = rotated.entity().getFamilyId();
        String accessToken = jwtTokenService.generateAccessToken(principal, sessionId);
        return new AuthTokenResponse(
                "Bearer",
                accessToken,
                jwtTokenService.getAccessExpirationSeconds(),
                rotated.rawToken(),
                sessionId,
                toUserMe(principal)
        );
    }

    @Transactional
    public void logout(LogoutRequest request, String ipAddress) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        refreshTokenService.revokeToken(request.refreshToken());
        if (request.sessionTokenId() != null && !request.sessionTokenId().isBlank()) {
            loginSessionRepository.findBySessionTokenId(request.sessionTokenId()).ifPresent(session -> {
                if (session.getUser().getId().equals(current.getUserId()) && session.getEndedAt() == null) {
                    session.setEndedAt(LocalDateTime.now());
                    loginSessionRepository.save(session);
                }
            });
        }
        auditService.record(
                current.getUserId(),
                current.getUsername(),
                "LOGOUT",
                "User",
                String.valueOf(current.getUserId()),
                null,
                null,
                "User signed out",
                null,
                null,
                ipAddress,
                request.sessionTokenId()
        );
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request, String ipAddress) {
        AuthenticatedUser current = scopeSecurityService.requireCurrentUser();
        User user = userRepository.findById(current.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Authenticated user not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "Current password does not match");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_REUSE", "New password must differ from current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        if (user.getAccountStatus() == AccountStatus.PENDING_ACTIVATION) {
            user.setAccountStatus(AccountStatus.ACTIVE);
        }
        userRepository.save(user);
        refreshTokenService.revokeAllForUser(user.getId());

        auditService.record(
                user.getId(),
                user.getUsername(),
                "PASSWORD_CHANGED",
                "User",
                String.valueOf(user.getId()),
                null,
                null,
                "Password changed and existing refresh tokens revoked",
                null,
                null,
                ipAddress,
                null
        );
    }

    public UserMeResponse currentUserProfile() {
        return toUserMe(scopeSecurityService.requireCurrentUser());
    }

    private UserMeResponse toUserMe(AuthenticatedUser user) {
        return new UserMeResponse(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.isMustChangePassword(),
                user.getRoleCodes(),
                user.getPermissionCodes(),
                user.getAssignments()
        );
    }
}
