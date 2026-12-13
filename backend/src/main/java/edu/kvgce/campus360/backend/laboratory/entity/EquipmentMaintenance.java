package edu.kvgce.campus360.backend.laboratory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "equipment_maintenance")
public class EquipmentMaintenance {
    public enum MaintenanceType { CALIBRATION, REPAIR, ROUTINE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private LaboratoryEquipment equipment;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_type", nullable = false, columnDefinition = "ENUM('CALIBRATION','REPAIR','ROUTINE')")
    private MaintenanceType maintenanceType;

    @Column(name = "performed_date", nullable = false)
    private LocalDate performedDate;

    @Column(length = 500)
    private String notes;

    @Column(name = "performed_by", length = 150)
    private String performedBy;

    public Long getId() { return id; }
    public LaboratoryEquipment getEquipment() { return equipment; }
    public void setEquipment(LaboratoryEquipment equipment) { this.equipment = equipment; }
    public MaintenanceType getMaintenanceType() { return maintenanceType; }
    public void setMaintenanceType(MaintenanceType maintenanceType) { this.maintenanceType = maintenanceType; }
    public LocalDate getPerformedDate() { return performedDate; }
    public void setPerformedDate(LocalDate performedDate) { this.performedDate = performedDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }
}
