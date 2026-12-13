package edu.kvgce.campus360.backend.laboratory.service;

import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.Laboratory;
import edu.kvgce.campus360.backend.institution.repository.LaboratoryRepository;
import edu.kvgce.campus360.backend.laboratory.entity.EquipmentMaintenance;
import edu.kvgce.campus360.backend.laboratory.entity.EquipmentMaintenance.MaintenanceType;
import edu.kvgce.campus360.backend.laboratory.entity.LaboratoryEquipment;
import edu.kvgce.campus360.backend.laboratory.entity.LaboratoryEquipment.ConditionStatus;
import edu.kvgce.campus360.backend.laboratory.repository.EquipmentMaintenanceRepository;
import edu.kvgce.campus360.backend.laboratory.repository.LaboratoryEquipmentRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaboratoryService {

    private final LaboratoryRepository laboratoryRepository;
    private final LaboratoryEquipmentRepository equipmentRepository;
    private final EquipmentMaintenanceRepository maintenanceRepository;

    public LaboratoryService(
            LaboratoryRepository laboratoryRepository,
            LaboratoryEquipmentRepository equipmentRepository,
            EquipmentMaintenanceRepository maintenanceRepository) {
        this.laboratoryRepository = laboratoryRepository;
        this.equipmentRepository = equipmentRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    @Transactional
    public Long addEquipment(Long labId, String code, String name, LocalDate purchaseDate, ConditionStatus status) {
        Laboratory lab = laboratoryRepository.findById(labId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LAB_NOT_FOUND", "Laboratory not found"));
        LaboratoryEquipment eq = new LaboratoryEquipment();
        eq.setLaboratory(lab);
        eq.setEquipmentCode(code.trim());
        eq.setName(name.trim());
        eq.setPurchaseDate(purchaseDate);
        eq.setConditionStatus(status != null ? status : ConditionStatus.GOOD);
        return equipmentRepository.save(eq).getId();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listEquipment(Long labId) {
        return equipmentRepository.findByLaboratoryId(labId).stream()
                .map(e -> Map.<String, Object>of("id", e.getId(), "code", e.getEquipmentCode(),
                        "name", e.getName(), "condition", e.getConditionStatus().name()))
                .toList();
    }

    @Transactional
    public Long recordMaintenance(Long equipmentId, MaintenanceType type, LocalDate date, String notes, String performedBy) {
        LaboratoryEquipment eq = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EQUIPMENT_NOT_FOUND", "Equipment not found"));
        EquipmentMaintenance em = new EquipmentMaintenance();
        em.setEquipment(eq);
        em.setMaintenanceType(type);
        em.setPerformedDate(date);
        em.setNotes(notes);
        em.setPerformedBy(performedBy);
        return maintenanceRepository.save(em).getId();
    }
}
