package edu.kvgce.campus360.backend.hostel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "hostel_beds")
public class HostelBed {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostel_room_id", nullable = false)
    private HostelRoom hostelRoom;

    @Column(name = "bed_code", nullable = false, length = 16)
    private String bedCode;

    @Column(nullable = false)
    private boolean occupied = false;

    public Long getId() { return id; }
    public HostelRoom getHostelRoom() { return hostelRoom; }
    public void setHostelRoom(HostelRoom hostelRoom) { this.hostelRoom = hostelRoom; }
    public String getBedCode() { return bedCode; }
    public void setBedCode(String bedCode) { this.bedCode = bedCode; }
    public boolean isOccupied() { return occupied; }
    public void setOccupied(boolean occupied) { this.occupied = occupied; }
}
