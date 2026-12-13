package edu.kvgce.campus360.backend.institution.controller;

import edu.kvgce.campus360.backend.institution.dto.CampusRequest;
import edu.kvgce.campus360.backend.institution.dto.CampusResponse;
import edu.kvgce.campus360.backend.institution.dto.ClassroomRequest;
import edu.kvgce.campus360.backend.institution.dto.ClassroomResponse;
import edu.kvgce.campus360.backend.institution.dto.CollegeRequest;
import edu.kvgce.campus360.backend.institution.dto.CollegeResponse;
import edu.kvgce.campus360.backend.institution.dto.OfficeRequest;
import edu.kvgce.campus360.backend.institution.dto.OfficeResponse;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/institution")
public class CollegeStructureController {

    private final CollegeStructureService collegeStructureService;

    public CollegeStructureController(CollegeStructureService collegeStructureService) {
        this.collegeStructureService = collegeStructureService;
    }

    @GetMapping("/colleges")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<CollegeResponse> listColleges(
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return collegeStructureService.listColleges(active, pageable);
    }

    @GetMapping("/colleges/{id}")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public CollegeResponse getCollege(@PathVariable Long id) {
        return collegeStructureService.getCollege(id);
    }

    @PostMapping("/colleges")
    @PreAuthorize("@perm.has('PLATFORM_MANAGE')")
    public ResponseEntity<CollegeResponse> createCollege(@Valid @RequestBody CollegeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collegeStructureService.createCollege(request));
    }

    @PutMapping("/colleges/{id}")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public CollegeResponse updateCollege(@PathVariable Long id, @Valid @RequestBody CollegeRequest request) {
        return collegeStructureService.updateCollege(id, request);
    }

    @GetMapping("/campuses")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<CampusResponse> listCampuses(
            @RequestParam Long collegeId,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return collegeStructureService.listCampuses(collegeId, active, pageable);
    }

    @PostMapping("/campuses")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<CampusResponse> createCampus(@Valid @RequestBody CampusRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collegeStructureService.createCampus(request));
    }

    @GetMapping("/offices")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<OfficeResponse> listOffices(
            @RequestParam Long collegeId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return collegeStructureService.listOffices(collegeId, pageable);
    }

    @PostMapping("/offices")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<OfficeResponse> createOffice(@Valid @RequestBody OfficeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collegeStructureService.createOffice(request));
    }

    @GetMapping("/classrooms")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<ClassroomResponse> listClassrooms(
            @RequestParam Long collegeId,
            @PageableDefault(size = 50) Pageable pageable
    ) {
        return collegeStructureService.listClassrooms(collegeId, pageable);
    }

    @PostMapping("/classrooms")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<ClassroomResponse> createClassroom(@Valid @RequestBody ClassroomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collegeStructureService.createClassroom(request));
    }
}
