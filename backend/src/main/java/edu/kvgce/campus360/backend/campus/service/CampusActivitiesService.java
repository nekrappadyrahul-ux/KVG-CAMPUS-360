package edu.kvgce.campus360.backend.campus.service;

import edu.kvgce.campus360.backend.campus.entity.Company;
import edu.kvgce.campus360.backend.campus.entity.Placement;
import edu.kvgce.campus360.backend.campus.entity.Project;
import edu.kvgce.campus360.backend.campus.entity.Project.ProjectType;
import edu.kvgce.campus360.backend.campus.entity.ProjectMember;
import edu.kvgce.campus360.backend.campus.entity.ProjectReview;
import edu.kvgce.campus360.backend.campus.entity.SportsEvent;
import edu.kvgce.campus360.backend.campus.entity.SportsEvent.EventCategory;
import edu.kvgce.campus360.backend.campus.entity.SportsTeam;
import edu.kvgce.campus360.backend.campus.repository.CompanyRepository;
import edu.kvgce.campus360.backend.campus.repository.PlacementRepository;
import edu.kvgce.campus360.backend.campus.repository.ProjectMemberRepository;
import edu.kvgce.campus360.backend.campus.repository.ProjectRepository;
import edu.kvgce.campus360.backend.campus.repository.ProjectReviewRepository;
import edu.kvgce.campus360.backend.campus.repository.SportsEventRepository;
import edu.kvgce.campus360.backend.campus.repository.SportsTeamRepository;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.institution.repository.DepartmentRepository;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CampusActivitiesService {

    private final SportsEventRepository eventRepository;
    private final SportsTeamRepository teamRepository;
    private final CompanyRepository companyRepository;
    private final PlacementRepository placementRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectReviewRepository projectReviewRepository;
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final EmployeeRepository employeeRepository;

    public CampusActivitiesService(
            SportsEventRepository eventRepository, SportsTeamRepository teamRepository,
            CompanyRepository companyRepository, PlacementRepository placementRepository,
            ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
            ProjectReviewRepository projectReviewRepository, CollegeRepository collegeRepository,
            DepartmentRepository departmentRepository, AcademicYearRepository academicYearRepository,
            EmployeeRepository employeeRepository) {
        this.eventRepository = eventRepository;
        this.teamRepository = teamRepository;
        this.companyRepository = companyRepository;
        this.placementRepository = placementRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectReviewRepository = projectReviewRepository;
        this.collegeRepository = collegeRepository;
        this.departmentRepository = departmentRepository;
        this.academicYearRepository = academicYearRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public Long createSportsEvent(Long collegeId, String title, EventCategory category, LocalDate date, Long coordinatorEmpId) {
        College c = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        SportsEvent ev = new SportsEvent();
        ev.setCollege(c);
        ev.setTitle(title.trim());
        ev.setCategory(category);
        ev.setEventDate(date);
        ev.setCoordinatorEmployeeId(coordinatorEmpId);
        return eventRepository.save(ev).getId();
    }

    @Transactional
    public Long addSportsTeam(Long eventId, String teamName, Long captainStudentId, String achievement) {
        SportsEvent ev = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Sports event not found"));
        SportsTeam t = new SportsTeam();
        t.setSportsEvent(ev);
        t.setTeamName(teamName.trim());
        t.setCaptainStudentId(captainStudentId);
        t.setAchievement(achievement);
        return teamRepository.save(t).getId();
    }

    @Transactional
    public Long createCompany(String name, String industry, String website, String hrEmail) {
        Company c = new Company();
        c.setName(name.trim());
        c.setIndustry(industry);
        c.setWebsite(website);
        c.setHrContactEmail(hrEmail);
        return companyRepository.save(c).getId();
    }

    @Transactional
    public Long createPlacementDrive(Long companyId, Long ayId, String title, LocalDate date, BigDecimal minCgpa, Integer maxBacklogs, BigDecimal packageLpa) {
        Company comp = companyRepository.findById(companyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND", "Company not found"));
        AcademicYear ay = academicYearRepository.findById(ayId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        Placement p = new Placement();
        p.setCompany(comp);
        p.setAcademicYear(ay);
        p.setDriveTitle(title.trim());
        p.setDriveDate(date);
        p.setMinCgpa(minCgpa);
        p.setMaxActiveBacklogs(maxBacklogs);
        p.setPackageLpa(packageLpa);
        return placementRepository.save(p).getId();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPlacements(Long ayId) {
        return placementRepository.findByAcademicYearIdOrderByDriveDateDesc(ayId).stream()
                .map(p -> Map.<String, Object>of("id", p.getId(), "company", p.getCompany().getName(),
                        "driveTitle", p.getDriveTitle(),
                        "packageLpa", p.getPackageLpa() != null ? p.getPackageLpa() : BigDecimal.ZERO))
                .toList();
    }

    @Transactional
    public Long createProject(Long deptId, Long ayId, ProjectType type, String title, String problemStatement, Long guideEmpId, List<Long> studentIds) {
        Department d = departmentRepository.findById(deptId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DEPT_NOT_FOUND", "Department not found"));
        AcademicYear ay = academicYearRepository.findById(ayId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        Employee guide = employeeRepository.findById(guideEmpId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GUIDE_NOT_FOUND", "Guide not found"));

        Project prj = new Project();
        prj.setDepartment(d);
        prj.setAcademicYear(ay);
        prj.setProjectType(type);
        prj.setTitle(title.trim());
        prj.setProblemStatement(problemStatement);
        prj.setGuide(guide);
        Project saved = projectRepository.save(prj);

        if (studentIds != null) {
            for (Long sid : studentIds) {
                ProjectMember pm = new ProjectMember();
                pm.setProjectId(saved.getId());
                pm.setStudentId(sid);
                projectMemberRepository.save(pm);
            }
        }
        return saved.getId();
    }

    @Transactional
    public Long addProjectReview(Long projectId, String stage, LocalDate date, BigDecimal marks, String feedback, Long reviewerEmpId) {
        Project prj = projectRepository.findById(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "Project not found"));
        ProjectReview rev = new ProjectReview();
        rev.setProject(prj);
        rev.setReviewStage(stage.trim());
        rev.setReviewDate(date);
        rev.setMarks(marks);
        rev.setFeedback(feedback);
        rev.setReviewerEmployeeId(reviewerEmpId);
        return projectReviewRepository.save(rev).getId();
    }
}
