package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.Scheme;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchemeRepository extends JpaRepository<Scheme, Long> {
    Optional<Scheme> findByCodeIgnoreCase(String code);
}
