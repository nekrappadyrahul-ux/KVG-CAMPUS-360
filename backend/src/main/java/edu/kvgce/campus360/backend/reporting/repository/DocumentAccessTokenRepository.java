package edu.kvgce.campus360.backend.reporting.repository;

import edu.kvgce.campus360.backend.reporting.entity.DocumentAccessToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentAccessTokenRepository extends JpaRepository<DocumentAccessToken, Long> {
    Optional<DocumentAccessToken> findByTokenHash(String tokenHash);
}
