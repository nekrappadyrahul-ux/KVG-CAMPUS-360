package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.security.dto.RoleAssignmentSummary;
import edu.kvgce.campus360.backend.security.entity.Permission;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public CustomUserDetailsService(UserRepository userRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUser loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameIgnoreCase(identifier)
                .or(() -> userRepository.findByEmailIgnoreCase(identifier))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return buildAuthenticatedUser(user);
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser loadUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return buildAuthenticatedUser(user);
    }

    private AuthenticatedUser buildAuthenticatedUser(User user) {
        List<UserRole> activeAssignments = userRoleRepository.findActiveAssignments(user.getId(), LocalDate.now());
        Set<String> roleCodes = new LinkedHashSet<>();
        Set<String> permissionCodes = new LinkedHashSet<>();
        List<RoleAssignmentSummary> summaries = new ArrayList<>();
        List<GrantedAuthority> authorities = new ArrayList<>();

        for (UserRole ur : activeAssignments) {
            String roleCode = ur.getRole().getCode();
            if (roleCodes.add(roleCode)) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + roleCode));
            }
            for (Permission perm : ur.getRole().getPermissions()) {
                if (permissionCodes.add(perm.getCode())) {
                    authorities.add(new SimpleGrantedAuthority(perm.getCode()));
                }
            }
            summaries.add(new RoleAssignmentSummary(
                    roleCode,
                    ur.getRole().getName(),
                    ur.getRole().getScopeType(),
                    ur.getCollegeId(),
                    ur.getDepartmentId(),
                    ur.getOfficeId()
            ));
        }

        boolean nonLocked = user.getLockedUntil() == null || user.getLockedUntil().isBefore(LocalDateTime.now());
        return new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getAccountStatus(),
                user.isMustChangePassword(),
                nonLocked,
                roleCodes,
                permissionCodes,
                summaries,
                authorities
        );
    }
}
