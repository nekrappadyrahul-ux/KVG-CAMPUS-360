package edu.kvgce.campus360.backend.hostel.dto;

import edu.kvgce.campus360.backend.hostel.entity.Hostel.HostelType;
import edu.kvgce.campus360.backend.hostel.entity.HostelRoom.BathroomType;
import edu.kvgce.campus360.backend.hostel.entity.HostelRoom.SharingType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public final class HostelDtos {
    private HostelDtos() {}
    public record CreateHostelRequest(@NotNull Long collegeId, @NotBlank String code, @NotBlank String name, @NotNull HostelType hostelType, Long wardenEmployeeId) {}
    public record CreateBlockRequest(@NotNull Long hostelId, @NotBlank String blockName, @Min(1) int floorsCount) {}
    public record CreateRoomRequest(@NotNull Long hostelBlockId, int floorNumber, @NotBlank String roomNumber, @NotNull SharingType sharingType, @NotNull BathroomType bathroomType, @Min(1) int capacity) {}
    public record CreateBedRequest(@NotNull Long hostelRoomId, @NotBlank String bedCode) {}
    public record AllocateBedRequest(@NotNull Long studentId, @NotNull Long hostelBedId, @NotNull Long academicYearId, @NotNull LocalDate checkInDate) {}
    public record ComplaintRequest(@NotNull Long hostelId, @NotNull Long studentId, @NotBlank String category, @NotBlank String description) {}
}
