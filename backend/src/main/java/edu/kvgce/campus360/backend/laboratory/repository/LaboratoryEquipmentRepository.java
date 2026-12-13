package edu.kvgce.campus360.backend.laboratory.repository;
import edu.kvgce.campus360.backend.laboratory.entity.LaboratoryEquipment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LaboratoryEquipmentRepository extends JpaRepository<LaboratoryEquipment, Long> {
    List<LaboratoryEquipment> findByLaboratoryId(Long laboratoryId);
}
