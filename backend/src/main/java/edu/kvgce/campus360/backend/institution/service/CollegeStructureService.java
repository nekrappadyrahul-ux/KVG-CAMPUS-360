package edu.kvgce.campus360.backend.institution.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.dto.CampusRequest;
import edu.kvgce.campus360.backend.institution.dto.CampusResponse;
import edu.kvgce.campus360.backend.institution.dto.ClassroomRequest;
import edu.kvgce.campus360.backend.institution.dto.ClassroomResponse;
import edu.kvgce.campus360.backend.institution.dto.CollegeRequest;
import edu.kvgce.campus360.backend.institution.dto.CollegeResponse;
import edu.kvgce.campus360.backend.institution.dto.OfficeRequest;
import edu.kvgce.campus360.backend.institution.dto.OfficeResponse;
import edu.kvgce.campus360.backend.institution.entity.Campus;
import edu.kvgce.campus360.backend.institution.entity.Classroom;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Office;
import edu.kvgce.campus360.backend.institution.repository.CampusRepository;
import edu.kvgce.campus360.backend.institution.repository.ClassroomRepository;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.institution.repository.OfficeRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollegeStructureService {

    private final CollegeRepository collegeRepository;
    private final CampusRepository campusRepository;
    private final OfficeRepository officeRepository;
    private final ClassroomRepository classroomRepository;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public CollegeStructureService(
            CollegeRepository collegeRepository,
            CampusRepository campusRepository,
            OfficeRepository officeRepository,
            ClassroomRepository classroomRepository,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.collegeRepository = collegeRepository;
        this.campusRepository = campusRepository;
        this.officeRepository = officeRepository;
        this.classroomRepository = classroomRepository;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<CollegeResponse> listColleges(Boolean active, Pageable pageable) {
        Page<College> page = active == null
                ? collegeRepository.findAll(pageable)
                : collegeRepository.findByActive(active, pageable);
        return page.map(this::toCollegeResponse);
    }

    @Transactional(readOnly = true)
    public CollegeResponse getCollege(Long id) {
        return toCollegeResponse(requireCollege(id));
    }

    @Transactional
    public CollegeResponse createCollege(CollegeRequest request) {
        String code = request.code().trim().toUpperCase();
        if (collegeRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_COLLEGE_CODE", "College code already exists: " + code);
        }
        College college = new College();
        applyCollegeFields(college, code, request);
        College saved = collegeRepository.save(college);
        recordAudit("COLLEGE_CREATE", "College", saved.getId(), "Created college " + saved.getCode());
        return toCollegeResponse(saved);
    }

    @Transactional
    public CollegeResponse updateCollege(Long id, CollegeRequest request) {
        College college = requireCollege(id);
        String code = request.code().trim().toUpperCase();
        if (!college.getCode().equalsIgnoreCase(code) && collegeRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_COLLEGE_CODE", "College code already exists: " + code);
        }
        applyCollegeFields(college, code, request);
        College saved = collegeRepository.save(college);
        recordAudit("COLLEGE_UPDATE", "College", saved.getId(), "Updated college " + saved.getCode());
        return toCollegeResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<CampusResponse> listCampuses(Long collegeId, Boolean active, Pageable pageable) {
        Page<Campus> page = active == null
                ? campusRepository.findByCollegeId(collegeId, pageable)
                : campusRepository.findByCollegeIdAndActive(collegeId, active, pageable);
        return page.map(this::toCampusResponse);
    }

    @Transactional
    public CampusResponse createCampus(CampusRequest request) {
        College college = requireCollege(request.collegeId());
        String code = request.code().trim().toUpperCase();
        if (campusRepository.existsByCollegeIdAndCodeIgnoreCase(college.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_CAMPUS_CODE", "Campus code already exists in college: " + code);
        }
        Campus campus = new Campus();
        campus.setCollege(college);
        campus.setCode(code);
        campus.setName(request.name().trim());
        campus.setLocationDetails(request.locationDetails());
        Campus saved = campusRepository.save(campus);
        recordAudit("CAMPUS_CREATE", "Campus", saved.getId(), "Created campus " + saved.getCode());
        return toCampusResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<OfficeResponse> listOffices(Long collegeId, Pageable pageable) {
        return officeRepository.findByCollegeId(collegeId, pageable).map(this::toOfficeResponse);
    }

    @Transactional
    public OfficeResponse createOffice(OfficeRequest request) {
        College college = requireCollege(request.collegeId());
        String code = request.code().trim().toUpperCase();
        if (officeRepository.existsByCollegeIdAndCodeIgnoreCase(college.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_OFFICE_CODE", "Office code already exists in college: " + code);
        }
        Office office = new Office();
        office.setCollege(college);
        office.setCode(code);
        office.setName(request.name().trim());
        office.setOfficeType(request.officeType().trim().toUpperCase());
        office.setEmail(request.email());
        office.setPhone(request.phone());
        Office saved = officeRepository.save(office);
        recordAudit("OFFICE_CREATE", "Office", saved.getId(), "Created office " + saved.getCode());
        return toOfficeResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ClassroomResponse> listClassrooms(Long collegeId, Pageable pageable) {
        return classroomRepository.findByCollegeId(collegeId, pageable).map(this::toClassroomResponse);
    }

    @Transactional
    public ClassroomResponse createClassroom(ClassroomRequest request) {
        College college = requireCollege(request.collegeId());
        String roomCode = request.roomCode().trim().toUpperCase();
        if (classroomRepository.existsByCollegeIdAndRoomCodeIgnoreCase(college.getId(), roomCode)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_ROOM_CODE", "Classroom code already exists in college: " + roomCode);
        }
        Campus campus = null;
        if (request.campusId() != null) {
            campus = campusRepository.findById(request.campusId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CAMPUS_NOT_FOUND", "Campus not found"));
            if (!campus.getCollege().getId().equals(college.getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "CAMPUS_COLLEGE_MISMATCH", "Campus does not belong to target college");
            }
        }
        Classroom room = new Classroom();
        room.setCollege(college);
        room.setCampus(campus);
        room.setRoomCode(roomCode);
        room.setBuildingName(request.buildingName());
        room.setFloorLabel(request.floorLabel());
        room.setCapacity(request.capacity());
        room.setRoomType(request.roomType());
        Classroom saved = classroomRepository.save(room);
        recordAudit("CLASSROOM_CREATE", "Classroom", saved.getId(), "Created classroom " + saved.getRoomCode());
        return toClassroomResponse(saved);
    }

    public College requireCollege(Long id) {
        return collegeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found: " + id));
    }

    private void applyCollegeFields(College college, String code, CollegeRequest request) {
        college.setCode(code);
        college.setName(request.name().trim());
        college.setShortName(request.shortName().trim());
        if (request.affiliatedUniversity() != null && !request.affiliatedUniversity().isBlank()) {
            college.setAffiliatedUniversity(request.affiliatedUniversity().trim());
        }
        college.setAddressLine(request.addressLine());
        college.setCity(request.city());
        college.setDistrict(request.district());
        college.setState(request.state());
        college.setPostalCode(request.postalCode());
        college.setEmail(request.email());
        college.setPhone(request.phone());
        college.setWebsite(request.website());
    }

    private void recordAudit(String action, String entityType, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, entityType,
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }

    private CollegeResponse toCollegeResponse(College c) {
        return new CollegeResponse(c.getId(), c.getCode(), c.getName(), c.getShortName(), c.getAffiliatedUniversity(),
                c.getAddressLine(), c.getCity(), c.getDistrict(), c.getState(), c.getPostalCode(),
                c.getEmail(), c.getPhone(), c.getWebsite(), c.isActive());
    }

    private CampusResponse toCampusResponse(Campus c) {
        return new CampusResponse(c.getId(), c.getCollege().getId(), c.getCode(), c.getName(), c.getLocationDetails(), c.isActive());
    }

    private OfficeResponse toOfficeResponse(Office o) {
        return new OfficeResponse(o.getId(), o.getCollege().getId(), o.getCode(), o.getName(), o.getOfficeType(),
                o.getEmail(), o.getPhone(), o.isActive());
    }

    private ClassroomResponse toClassroomResponse(Classroom r) {
        return new ClassroomResponse(r.getId(), r.getCollege().getId(),
                r.getCampus() != null ? r.getCampus().getId() : null,
                r.getRoomCode(), r.getBuildingName(), r.getFloorLabel(), r.getCapacity(), r.getRoomType(), r.isActive());
    }
}
