package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.StaffTransfer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffTransferRepository extends JpaRepository<StaffTransfer, Long> {
    List<StaffTransfer> findByEmployeeIdOrderByEffectiveDateDescIdDesc(Long employeeId);
}
