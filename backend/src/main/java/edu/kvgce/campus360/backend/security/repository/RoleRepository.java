package edu.kvgce.campus360.backend.security.repository;

import edu.kvgce.campus360.backend.security.entity.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByCode(String code);
}
