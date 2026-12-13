package edu.kvgce.campus360.backend.laboratory.repository;
import edu.kvgce.campus360.backend.laboratory.entity.EquipmentMaintenance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EquipmentMaintenanceRepository extends JpaRepository<EquipmentMaintenance, Long> {
    List<EquipmentMaintenance> findByEquipmentIdOrderByPerformedDateDesc(Long equipmentId);
}
