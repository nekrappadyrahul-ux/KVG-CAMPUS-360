package edu.kvgce.campus360.backend.laboratory.controller;

import edu.kvgce.campus360.backend.laboratory.entity.EquipmentMaintenance.MaintenanceType;
import edu.kvgce.campus360.backend.laboratory.entity.LaboratoryEquipment.ConditionStatus;
import edu.kvgce.campus360.backend.laboratory.service.LaboratoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/laboratories")
public class LaboratoryController {

    private final LaboratoryService service;

    public LaboratoryController(LaboratoryService service) {
        this.service = service;
    }

    public record AddEquipmentRequest(@NotNull Long laboratoryId, @NotBlank String equipmentCode, @NotBlank String name, LocalDate purchaseDate, ConditionStatus conditionStatus) {}
    public record MaintenanceRequest(@NotNull MaintenanceType maintenanceType, @NotNull LocalDate performedDate, String notes, String performedBy) {}

    @PostMapping("/equipment")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('LAB_MANAGE')")
    public Map<String, Long> addEquipment(@Valid @RequestBody AddEquipmentRequest req) {
        return Map.of("id", service.addEquipment(req.laboratoryId(), req.equipmentCode(), req.name(), req.purchaseDate(), req.conditionStatus()));
    }

    @GetMapping("/equipment")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> listEquipment(@RequestParam Long laboratoryId) {
        return service.listEquipment(laboratoryId);
    }

    @PostMapping("/equipment/{equipmentId}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('LAB_MANAGE')")
    public Map<String, Long> recordMaintenance(@PathVariable Long equipmentId, @Valid @RequestBody MaintenanceRequest req) {
        return Map.of("id", service.recordMaintenance(equipmentId, req.maintenanceType(), req.performedDate(), req.notes(), req.performedBy()));
    }
}
