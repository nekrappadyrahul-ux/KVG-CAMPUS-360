package edu.kvgce.campus360.backend.student.controller;

import edu.kvgce.campus360.backend.student.dto.BulkImportResponse;
import edu.kvgce.campus360.backend.student.dto.GuardianLinkRequest;
import edu.kvgce.campus360.backend.student.dto.GuardianResponse;
import edu.kvgce.campus360.backend.student.dto.StudentPromoteRequest;
import edu.kvgce.campus360.backend.student.dto.StudentRegisterRequest;
import edu.kvgce.campus360.backend.student.dto.StudentResponse;
import edu.kvgce.campus360.backend.student.dto.UsnAssignRequest;
import edu.kvgce.campus360.backend.student.entity.StudentStatus;
import edu.kvgce.campus360.backend.student.service.GuardianService;
import edu.kvgce.campus360.backend.student.service.StudentService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService studentService;
    private final GuardianService guardianService;

    public StudentController(StudentService studentService, GuardianService guardianService) {
        this.studentService = studentService;
        this.guardianService = guardianService;
    }

    @PostMapping
    @PreAuthorize("@perm.has('STUDENT_MANAGE')")
    public ResponseEntity<StudentResponse> register(@Valid @RequestBody StudentRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.registerStudent(request));
    }

    @PostMapping(value = "/bulk-import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('STUDENT_MANAGE')")
    public BulkImportResponse bulkImport(
            @RequestParam Long collegeId,
            @RequestParam Long departmentId,
            @RequestParam Long programmeId,
            @RequestParam Long schemeId,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        return studentService.bulkImportExcel(collegeId, departmentId, programmeId, schemeId, file.getInputStream());
    }

    @GetMapping
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.hasRole('ADMISSION_OFFICER') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public Page<StudentResponse> search(
            @RequestParam Long collegeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) String query,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        return studentService.searchStudents(collegeId, departmentId, semester, sectionId, status, query, pageable);
    }

    @GetMapping("/me")
    @PreAuthorize("@perm.has('STUDENT_READ_OWN')")
    public StudentResponse myProfile() {
        return studentService.getMyStudentProfile();
    }

    @GetMapping("/parent/linked")
    @PreAuthorize("@perm.has('PARENT_READ_LINKED')")
    public List<StudentResponse> linkedStudents() {
        return studentService.getMyLinkedStudentsForParent();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public StudentResponse getStudent(@PathVariable Long id) {
        return studentService.getStudent(id);
    }

    @PostMapping("/{id}/usn")
    @PreAuthorize("@perm.has('STUDENT_MANAGE')")
    public StudentResponse assignUsn(@PathVariable Long id, @Valid @RequestBody UsnAssignRequest request) {
        return studentService.assignUsn(id, request);
    }

    @PostMapping("/{id}/promote")
    @PreAuthorize("@perm.has('STUDENT_MANAGE')")
    public StudentResponse promote(@PathVariable Long id, @Valid @RequestBody StudentPromoteRequest request) {
        return studentService.promoteOrUpdateAcademicState(id, request);
    }

    @PostMapping("/{id}/guardians")
    @PreAuthorize("@perm.has('STUDENT_MANAGE')")
    public ResponseEntity<GuardianResponse> linkGuardian(
            @PathVariable Long id,
            @Valid @RequestBody GuardianLinkRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guardianService.linkGuardian(id, request));
    }

    @GetMapping("/{id}/guardians")
    @PreAuthorize("isAuthenticated()")
    public List<GuardianResponse> listGuardians(@PathVariable Long id) {
        return guardianService.listStudentGuardians(id);
    }
}
