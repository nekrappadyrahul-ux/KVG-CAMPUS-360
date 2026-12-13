package edu.kvgce.campus360.backend.campus.controller;

import edu.kvgce.campus360.backend.campus.entity.Project.ProjectType;
import edu.kvgce.campus360.backend.campus.entity.SportsEvent.EventCategory;
import edu.kvgce.campus360.backend.campus.service.CampusActivitiesService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/campus")
public class CampusActivitiesController {

    private final CampusActivitiesService service;

    public CampusActivitiesController(CampusActivitiesService service) {
        this.service = service;
    }

    public record SportsEventReq(@NotNull Long collegeId, @NotBlank String title, @NotNull EventCategory category, @NotNull LocalDate eventDate, Long coordinatorEmployeeId) {}
    public record SportsTeamReq(@NotBlank String teamName, Long captainStudentId, String achievement) {}
    public record CompanyReq(@NotBlank String name, String industry, String website, String hrContactEmail) {}
    public record PlacementReq(@NotNull Long companyId, @NotNull Long academicYearId, @NotBlank String driveTitle, LocalDate driveDate, BigDecimal minCgpa, Integer maxActiveBacklogs, BigDecimal packageLpa) {}
    public record ProjectReq(@NotNull Long departmentId, @NotNull Long academicYearId, @NotNull ProjectType projectType, @NotBlank String title, String problemStatement, @NotNull Long guideEmployeeId, List<Long> studentIds) {}
    public record ProjectReviewReq(@NotBlank String reviewStage, @NotNull LocalDate reviewDate, BigDecimal marks, String feedback, @NotNull Long reviewerEmployeeId) {}

    @PostMapping("/sports/events")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('SPORTS_MANAGE')")
    public Map<String, Long> createEvent(@Valid @RequestBody SportsEventReq req) {
        return Map.of("id", service.createSportsEvent(req.collegeId(), req.title(), req.category(), req.eventDate(), req.coordinatorEmployeeId()));
    }

    @PostMapping("/sports/events/{eventId}/teams")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('SPORTS_MANAGE')")
    public Map<String, Long> addTeam(@PathVariable Long eventId, @Valid @RequestBody SportsTeamReq req) {
        return Map.of("id", service.addSportsTeam(eventId, req.teamName(), req.captainStudentId(), req.achievement()));
    }

    @PostMapping("/placements/companies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('PLACEMENT_MANAGE')")
    public Map<String, Long> createCompany(@Valid @RequestBody CompanyReq req) {
        return Map.of("id", service.createCompany(req.name(), req.industry(), req.website(), req.hrContactEmail()));
    }

    @PostMapping("/placements/drives")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('PLACEMENT_MANAGE')")
    public Map<String, Long> createDrive(@Valid @RequestBody PlacementReq req) {
        return Map.of("id", service.createPlacementDrive(req.companyId(), req.academicYearId(), req.driveTitle(), req.driveDate(), req.minCgpa(), req.maxActiveBacklogs(), req.packageLpa()));
    }

    @GetMapping("/placements/drives")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> listDrives(@RequestParam Long academicYearId) {
        return service.listPlacements(academicYearId);
    }

    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT') or @perm.has('STUDENT_READ_OWN')")
    public Map<String, Long> createProject(@Valid @RequestBody ProjectReq req) {
        return Map.of("id", service.createProject(req.departmentId(), req.academicYearId(), req.projectType(), req.title(), req.problemStatement(), req.guideEmployeeId(), req.studentIds()));
    }

    @PostMapping("/projects/{projectId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('MARKS_ENTER_ASSIGNED') or @perm.has('MARKS_APPROVE_DEPARTMENT')")
    public Map<String, Long> reviewProject(@PathVariable Long projectId, @Valid @RequestBody ProjectReviewReq req) {
        return Map.of("id", service.addProjectReview(projectId, req.reviewStage(), req.reviewDate(), req.marks(), req.feedback(), req.reviewerEmployeeId()));
    }
}
