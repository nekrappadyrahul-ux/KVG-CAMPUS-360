package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.security.dto.RoleAssignmentSummary;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AuthenticatedUser implements UserDetails {

    private final Long userId;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final AccountStatus accountStatus;
    private final boolean mustChangePassword;
    private final boolean nonLocked;
    private final Set<String> roleCodes;
    private final Set<String> permissionCodes;
    private final List<RoleAssignmentSummary> assignments;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(
            Long userId,
            String username,
            String email,
            String passwordHash,
            AccountStatus accountStatus,
            boolean mustChangePassword,
            boolean nonLocked,
            Set<String> roleCodes,
            Set<String> permissionCodes,
            List<RoleAssignmentSummary> assignments,
            Collection<? extends GrantedAuthority> authorities
    ) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.accountStatus = accountStatus;
        this.mustChangePassword = mustChangePassword;
        this.nonLocked = nonLocked;
        this.roleCodes = Set.copyOf(roleCodes);
        this.permissionCodes = Set.copyOf(permissionCodes);
        this.assignments = List.copyOf(assignments);
        this.authorities = List.copyOf(authorities);
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public Set<String> getRoleCodes() {
        return roleCodes;
    }

    public Set<String> getPermissionCodes() {
        return permissionCodes;
    }

    public List<RoleAssignmentSummary> getAssignments() {
        return assignments;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return nonLocked && accountStatus != AccountStatus.LOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return accountStatus == AccountStatus.ACTIVE || accountStatus == AccountStatus.PENDING_ACTIVATION;
    }
}
