package edu.kvgce.campus360.backend.staff.repository;

import edu.kvgce.campus360.backend.staff.entity.HodAppointment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HodAppointmentRepository extends JpaRepository<HodAppointment, Long> {
    Optional<HodAppointment> findByDepartmentIdAndActiveTrue(Long departmentId);
    List<HodAppointment> findByDepartmentIdOrderByEffectiveFromDescIdDesc(Long departmentId);
}
