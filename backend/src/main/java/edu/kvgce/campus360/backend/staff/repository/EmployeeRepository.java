package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
    Optional<Employee> findByUserId(Long userId);
    long countByCollegeId(Long collegeId);

    @Query("""
            SELECT e FROM Employee e
            LEFT JOIN e.currentDepartment d
            LEFT JOIN e.currentDesignation des
            WHERE e.college.id = :collegeId
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:designationId IS NULL OR des.id = :designationId)
              AND (:employmentType IS NULL OR e.employmentType = :employmentType)
              AND (:employmentStatus IS NULL OR e.employmentStatus = :employmentStatus)
              AND (:query IS NULL OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.officialEmail) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Employee> searchDirectory(
            @Param("collegeId") Long collegeId,
            @Param("departmentId") Long departmentId,
            @Param("designationId") Long designationId,
            @Param("employmentType") EmploymentType employmentType,
            @Param("employmentStatus") EmploymentStatus employmentStatus,
            @Param("query") String query,
            Pageable pageable
    );
}
