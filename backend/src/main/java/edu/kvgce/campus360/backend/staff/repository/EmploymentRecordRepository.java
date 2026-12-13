package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.EmploymentRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmploymentRecordRepository extends JpaRepository<EmploymentRecord, Long> {
    List<EmploymentRecord> findByEmployeeIdOrderByEffectiveFromDescIdDesc(Long employeeId);
}
