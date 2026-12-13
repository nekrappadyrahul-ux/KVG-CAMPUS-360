package edu.kvgce.campus360.backend.security.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.config.BootstrapAdminProperties;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Env-guarded bootstrap initializer for creating the first SUPER_ADMIN account when explicitly enabled.
 */
@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final BootstrapAdminProperties properties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public BootstrapAdminRunner(
            BootstrapAdminProperties properties,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled()) {
            return;
        }
        if (isBlank(properties.getUsername()) || isBlank(properties.getEmail()) || isBlank(properties.getInitialPassword())) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_ENABLED is true but username/email/initialPassword are missing");
        }
        if (userRepository.existsByUsernameIgnoreCase(properties.getUsername())
                || userRepository.existsByEmailIgnoreCase(properties.getEmail())) {
            return;
        }

        Role superAdminRole = roleRepository.findByCode("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role missing from database"));

        User admin = new User();
        admin.setUsername(properties.getUsername().trim());
        admin.setEmail(properties.getEmail().trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(properties.getInitialPassword()));
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setMustChangePassword(true);
        User saved = userRepository.save(admin);

        UserRole assignment = new UserRole();
        assignment.setUser(saved);
        assignment.setRole(superAdminRole);
        assignment.setEffectiveFrom(LocalDate.now());
        assignment.setActive(true);
        userRoleRepository.save(assignment);

        auditService.record(
                saved.getId(),
                saved.getUsername(),
                "BOOTSTRAP_SUPER_ADMIN_CREATED",
                "User",
                String.valueOf(saved.getId()),
                null,
                null,
                "Initial SUPER_ADMIN provisioned via bootstrap environment configuration",
                "SYSTEM",
                null,
                null,
                null
        );
        log.info("Provisioned initial SUPER_ADMIN account '{}'", saved.getUsername());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
