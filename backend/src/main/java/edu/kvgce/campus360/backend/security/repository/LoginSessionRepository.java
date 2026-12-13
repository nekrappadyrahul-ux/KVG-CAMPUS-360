package edu.kvgce.campus360.backend.security.repository;

import edu.kvgce.campus360.backend.security.entity.LoginSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginSessionRepository extends JpaRepository<LoginSession, Long> {
    Optional<LoginSession> findBySessionTokenId(String sessionTokenId);
}
