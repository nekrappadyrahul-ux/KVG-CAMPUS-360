package edu.kvgce.campus360.backend.hostel.entity;

import edu.kvgce.campus360.backend.institution.entity.College;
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

@Entity
@Table(name = "hostels")
public class Hostel {
    public enum HostelType { BOYS, GIRLS }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 180)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "hostel_type", nullable = false, columnDefinition = "ENUM('BOYS','GIRLS')")
    private HostelType hostelType;

    @Column(name = "warden_employee_id")
    private Long wardenEmployeeId;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public HostelType getHostelType() { return hostelType; }
    public void setHostelType(HostelType hostelType) { this.hostelType = hostelType; }
    public Long getWardenEmployeeId() { return wardenEmployeeId; }
    public void setWardenEmployeeId(Long wardenEmployeeId) { this.wardenEmployeeId = wardenEmployeeId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
