package edu.kvgce.campus360.backend.security.repository;

import edu.kvgce.campus360.backend.security.entity.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    @Query("""
            SELECT ur FROM UserRole ur
            JOIN FETCH ur.role r
            LEFT JOIN FETCH r.permissions
            WHERE ur.user.id = :userId
              AND ur.active = true
              AND ur.effectiveFrom <= :onDate
              AND (ur.effectiveTo IS NULL OR ur.effectiveTo >= :onDate)
            """)
    List<UserRole> findActiveAssignments(@Param("userId") Long userId, @Param("onDate") LocalDate onDate);

    List<UserRole> findByRoleCodeAndDepartmentIdAndActiveTrue(String roleCode, Long departmentId);
}
