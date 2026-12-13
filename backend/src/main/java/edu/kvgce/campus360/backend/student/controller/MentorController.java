package edu.kvgce.campus360.backend.student.controller;

import edu.kvgce.campus360.backend.student.dto.MentorAssignRequest;
import edu.kvgce.campus360.backend.student.dto.MentorAssignmentResponse;
import edu.kvgce.campus360.backend.student.dto.MentorWorkloadResponse;
import edu.kvgce.campus360.backend.student.service.MentorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mentors")
public class MentorController {

    private final MentorService mentorService;

    public MentorController(MentorService mentorService) {
        this.mentorService = mentorService;
    }

    @PostMapping("/assignments")
    @PreAuthorize("@perm.has('STUDENT_MANAGE') or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public ResponseEntity<MentorAssignmentResponse> assignMentor(@Valid @RequestBody MentorAssignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mentorService.assignMentor(request));
    }

    @GetMapping("/my-mentees")
    @PreAuthorize("@perm.has('STUDENT_READ_MENTEES')")
    public List<MentorAssignmentResponse> myMentees() {
        return mentorService.listMyMentees();
    }

    @GetMapping("/{mentorEmployeeId}/workload")
    @PreAuthorize("@perm.canReadCollegeStructure() or @perm.has('DEPARTMENT_MANAGE_OWN')")
    public MentorWorkloadResponse workload(@PathVariable Long mentorEmployeeId) {
        return mentorService.getMentorWorkload(mentorEmployeeId);
    }
}
