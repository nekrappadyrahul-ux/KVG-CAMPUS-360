package edu.kvgce.campus360.backend.hostel.entity;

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
@Table(name = "hostel_rooms")
public class HostelRoom {
    public enum SharingType { SINGLE, TWO_SHARING, THREE_SHARING, DORMITORY }
    public enum BathroomType { ATTACHED, COMMON }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostel_block_id", nullable = false)
    private HostelBlock hostelBlock;

    @Column(name = "floor_number", nullable = false)
    private int floorNumber;

    @Column(name = "room_number", nullable = false, length = 32)
    private String roomNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "sharing_type", nullable = false, columnDefinition = "ENUM('SINGLE','TWO_SHARING','THREE_SHARING','DORMITORY')")
    private SharingType sharingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "bathroom_type", nullable = false, columnDefinition = "ENUM('ATTACHED','COMMON')")
    private BathroomType bathroomType;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "facilities_json", columnDefinition = "JSON")
    private String facilitiesJson;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public HostelBlock getHostelBlock() { return hostelBlock; }
    public void setHostelBlock(HostelBlock hostelBlock) { this.hostelBlock = hostelBlock; }
    public int getFloorNumber() { return floorNumber; }
    public void setFloorNumber(int floorNumber) { this.floorNumber = floorNumber; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public SharingType getSharingType() { return sharingType; }
    public void setSharingType(SharingType sharingType) { this.sharingType = sharingType; }
    public BathroomType getBathroomType() { return bathroomType; }
    public void setBathroomType(BathroomType bathroomType) { this.bathroomType = bathroomType; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public String getFacilitiesJson() { return facilitiesJson; }
    public void setFacilitiesJson(String facilitiesJson) { this.facilitiesJson = facilitiesJson; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
