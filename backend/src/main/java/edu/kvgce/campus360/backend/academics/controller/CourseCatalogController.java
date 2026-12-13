package edu.kvgce.campus360.backend.academics.controller;

import edu.kvgce.campus360.backend.academics.dto.CourseRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectAllocationRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectRequest;
import edu.kvgce.campus360.backend.academics.service.CourseCatalogService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/academics")
public class CourseCatalogController {

    private final CourseCatalogService courseCatalogService;

    public CourseCatalogController(CourseCatalogService courseCatalogService) {
        this.courseCatalogService = courseCatalogService;
    }

    @PostMapping("/courses")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('DEPARTMENT_MANAGE_OWN') or @perm.has('VTU_SCHEME_CONFIGURE')")
    public ResponseEntity<Map<String, Long>> createCourse(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", courseCatalogService.createCourse(request)));
    }

    @PostMapping("/subjects")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('DEPARTMENT_MANAGE_OWN') or @perm.has('VTU_SCHEME_CONFIGURE')")
    public ResponseEntity<Map<String, Long>> createSubject(@Valid @RequestBody SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", courseCatalogService.createSubject(request)));
    }

    @PostMapping("/subject-allocations")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public ResponseEntity<Map<String, Long>> allocateSubject(@Valid @RequestBody SubjectAllocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", courseCatalogService.allocateSubjectFaculty(request)));
    }
}
