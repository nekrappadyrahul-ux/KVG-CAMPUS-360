package edu.kvgce.campus360.backend.institution.controller;

import edu.kvgce.campus360.backend.institution.dto.AcademicYearRequest;
import edu.kvgce.campus360.backend.institution.dto.AcademicYearResponse;
import edu.kvgce.campus360.backend.institution.dto.SectionRequest;
import edu.kvgce.campus360.backend.institution.dto.SectionResponse;
import edu.kvgce.campus360.backend.institution.dto.SemesterRequest;
import edu.kvgce.campus360.backend.institution.dto.SemesterResponse;
import edu.kvgce.campus360.backend.institution.entity.SemesterStatus;
import edu.kvgce.campus360.backend.institution.service.AcademicCalendarService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/institution")
public class AcademicCalendarController {

    private final AcademicCalendarService academicCalendarService;

    public AcademicCalendarController(AcademicCalendarService academicCalendarService) {
        this.academicCalendarService = academicCalendarService;
    }

    @GetMapping("/academic-years")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<AcademicYearResponse> listAcademicYears(
            @RequestParam Long collegeId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return academicCalendarService.listAcademicYears(collegeId, pageable);
    }

    @PostMapping("/academic-years")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<AcademicYearResponse> createAcademicYear(@Valid @RequestBody AcademicYearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicCalendarService.createAcademicYear(request));
    }

    @PostMapping("/academic-years/{id}/set-current")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public AcademicYearResponse setCurrentAcademicYear(@PathVariable Long id) {
        return academicCalendarService.setCurrentAcademicYear(id);
    }

    @GetMapping("/semesters")
    @PreAuthorize("@perm.canReadCollegeStructure()")
    public Page<SemesterResponse> listSemesters(
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long programmeId,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return academicCalendarService.listSemesters(academicYearId, programmeId, pageable);
    }

    @PostMapping("/semesters")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<SemesterResponse> createSemester(@Valid @RequestBody SemesterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicCalendarService.createSemester(request));
    }

    @PatchMapping("/semesters/{id}/status")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE')")
    public SemesterResponse updateSemesterStatus(@PathVariable Long id, @RequestParam SemesterStatus status) {
        return academicCalendarService.updateSemesterStatus(id, status);
    }

    @GetMapping("/sections")
    @PreAuthorize("@perm.canAccessDepartment(#departmentId)")
    public Page<SectionResponse> listSections(
            @RequestParam Long departmentId,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return academicCalendarService.listSectionsByDepartment(departmentId, pageable);
    }

    @PostMapping("/sections")
    @PreAuthorize("@perm.canManageDepartment(#request.departmentId())")
    public ResponseEntity<SectionResponse> createSection(@Valid @RequestBody SectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicCalendarService.createSection(request));
    }
}
