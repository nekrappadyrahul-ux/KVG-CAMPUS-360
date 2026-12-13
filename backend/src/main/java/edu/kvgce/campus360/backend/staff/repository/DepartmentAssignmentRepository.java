package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.DepartmentAssignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentAssignmentRepository extends JpaRepository<DepartmentAssignment, Long> {
    List<DepartmentAssignment> findByEmployeeIdAndActiveTrue(Long employeeId);
}
