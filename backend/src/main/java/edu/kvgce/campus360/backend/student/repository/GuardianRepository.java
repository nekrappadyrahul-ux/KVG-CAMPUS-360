package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.Guardian;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardianRepository extends JpaRepository<Guardian, Long> {
    Optional<Guardian> findByUserId(Long userId);
    Optional<Guardian> findByPhone(String phone);
}
