package edu.kvgce.campus360.backend.hostel.service;

import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.AllocateBedRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.ComplaintRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateBedRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateBlockRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateHostelRequest;
import edu.kvgce.campus360.backend.hostel.dto.HostelDtos.CreateRoomRequest;
import edu.kvgce.campus360.backend.hostel.entity.Hostel;
import edu.kvgce.campus360.backend.hostel.entity.HostelAllocation;
import edu.kvgce.campus360.backend.hostel.entity.HostelBed;
import edu.kvgce.campus360.backend.hostel.entity.HostelBlock;
import edu.kvgce.campus360.backend.hostel.entity.HostelComplaint;
import edu.kvgce.campus360.backend.hostel.entity.HostelRoom;
import edu.kvgce.campus360.backend.hostel.repository.HostelAllocationRepository;
import edu.kvgce.campus360.backend.hostel.repository.HostelBedRepository;
import edu.kvgce.campus360.backend.hostel.repository.HostelBlockRepository;
import edu.kvgce.campus360.backend.hostel.repository.HostelComplaintRepository;
import edu.kvgce.campus360.backend.hostel.repository.HostelRepository;
import edu.kvgce.campus360.backend.hostel.repository.HostelRoomRepository;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.repository.StudentRepository;
import edu.kvgce.campus360.backend.student.service.StudentService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HostelService {

    private final HostelRepository hostelRepository;
    private final HostelBlockRepository blockRepository;
    private final HostelRoomRepository roomRepository;
    private final HostelBedRepository bedRepository;
    private final HostelAllocationRepository allocationRepository;
    private final HostelComplaintRepository complaintRepository;
    private final CollegeRepository collegeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final StudentService studentService;
    private final ScopeSecurityService scopeSecurityService;

    public HostelService(
            HostelRepository hostelRepository,
            HostelBlockRepository blockRepository,
            HostelRoomRepository roomRepository,
            HostelBedRepository bedRepository,
            HostelAllocationRepository allocationRepository,
            HostelComplaintRepository complaintRepository,
            CollegeRepository collegeRepository,
            AcademicYearRepository academicYearRepository,
            StudentRepository studentRepository,
            StudentService studentService,
            ScopeSecurityService scopeSecurityService) {
        this.hostelRepository = hostelRepository;
        this.blockRepository = blockRepository;
        this.roomRepository = roomRepository;
        this.bedRepository = bedRepository;
        this.allocationRepository = allocationRepository;
        this.complaintRepository = complaintRepository;
        this.collegeRepository = collegeRepository;
        this.academicYearRepository = academicYearRepository;
        this.studentRepository = studentRepository;
        this.studentService = studentService;
        this.scopeSecurityService = scopeSecurityService;
    }

    @Transactional
    public Long createHostel(CreateHostelRequest req) {
        College college = collegeRepository.findById(req.collegeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        Hostel h = new Hostel();
        h.setCollege(college);
        h.setCode(req.code().trim());
        h.setName(req.name().trim());
        h.setHostelType(req.hostelType());
        h.setWardenEmployeeId(req.wardenEmployeeId());
        return hostelRepository.save(h).getId();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listHostels(Long collegeId) {
        return hostelRepository.findByCollegeIdAndActiveTrue(collegeId).stream()
                .map(h -> Map.<String, Object>of(
                        "id", h.getId(), "code", h.getCode(), "name", h.getName(),
                        "hostelType", h.getHostelType().name()))
                .toList();
    }

    @Transactional
    public Long createBlock(CreateBlockRequest req) {
        Hostel h = hostelRepository.findById(req.hostelId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOSTEL_NOT_FOUND", "Hostel not found"));
        HostelBlock b = new HostelBlock();
        b.setHostel(h);
        b.setBlockName(req.blockName().trim());
        b.setFloorsCount(req.floorsCount());
        return blockRepository.save(b).getId();
    }

    @Transactional
    public Long createRoom(CreateRoomRequest req) {
        HostelBlock b = blockRepository.findById(req.hostelBlockId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BLOCK_NOT_FOUND", "Hostel block not found"));
        HostelRoom r = new HostelRoom();
        r.setHostelBlock(b);
        r.setFloorNumber(req.floorNumber());
        r.setRoomNumber(req.roomNumber().trim());
        r.setSharingType(req.sharingType());
        r.setBathroomType(req.bathroomType());
        r.setCapacity(req.capacity());
        return roomRepository.save(r).getId();
    }

    @Transactional
    public Long createBed(CreateBedRequest req) {
        HostelRoom r = roomRepository.findById(req.hostelRoomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Hostel room not found"));
        HostelBed bed = new HostelBed();
        bed.setHostelRoom(r);
        bed.setBedCode(req.bedCode().trim());
        return bedRepository.save(bed).getId();
    }

    @Transactional
    public Long allocateBed(AllocateBedRequest req) {
        Student student = studentService.requireStudent(req.studentId());
        HostelBed bed = bedRepository.findById(req.hostelBedId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BED_NOT_FOUND", "Hostel bed not found"));
        if (bed.isOccupied()) {
            throw new ApiException(HttpStatus.CONFLICT, "BED_OCCUPIED", "Hostel bed is already occupied.");
        }
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));

        allocationRepository.findByStudentIdAndActiveTrue(student.getId()).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "STUDENT_ALREADY_ALLOCATED",
                    "Student already has an active hostel bed allocation.");
        });

        bed.setOccupied(true);
        bedRepository.save(bed);
        student.setHostelResident(true);
        studentRepository.save(student);

        HostelAllocation ha = new HostelAllocation();
        ha.setStudent(student);
        ha.setHostelBed(bed);
        ha.setAcademicYear(ay);
        ha.setCheckInDate(req.checkInDate());
        ha.setActive(true);
        ha.setAllocatedBy(scopeSecurityService.requireCurrentUser().getUserId());
        return allocationRepository.save(ha).getId();
    }

    @Transactional
    public void vacateBed(Long allocationId) {
        HostelAllocation ha = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ALLOCATION_NOT_FOUND", "Allocation not found"));
        if (!ha.isActive()) {
            return;
        }
        ha.setActive(false);
        ha.setCheckOutDate(LocalDate.now());
        allocationRepository.save(ha);

        HostelBed bed = ha.getHostelBed();
        bed.setOccupied(false);
        bedRepository.save(bed);

        Student s = ha.getStudent();
        s.setHostelResident(false);
        studentRepository.save(s);
    }

    @Transactional
    public Long submitComplaint(ComplaintRequest req) {
        Hostel h = hostelRepository.findById(req.hostelId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOSTEL_NOT_FOUND", "Hostel not found"));
        Student s = studentService.requireStudent(req.studentId());
        studentService.enforceReadAccess(s);
        HostelComplaint c = new HostelComplaint();
        c.setHostel(h);
        c.setStudent(s);
        c.setCategory(req.category().trim());
        c.setDescription(req.description().trim());
        return complaintRepository.save(c).getId();
    }
}
