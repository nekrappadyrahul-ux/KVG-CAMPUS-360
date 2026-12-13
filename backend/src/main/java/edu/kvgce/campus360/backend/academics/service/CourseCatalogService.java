package edu.kvgce.campus360.backend.academics.service;

import edu.kvgce.campus360.backend.academics.dto.CourseRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectAllocationRequest;
import edu.kvgce.campus360.backend.academics.dto.SubjectRequest;
import edu.kvgce.campus360.backend.academics.entity.Course;
import edu.kvgce.campus360.backend.academics.entity.Scheme;
import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.entity.SubjectAllocation;
import edu.kvgce.campus360.backend.academics.repository.CourseRepository;
import edu.kvgce.campus360.backend.academics.repository.SchemeRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectAllocationRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.service.AcademicCalendarService;
import edu.kvgce.campus360.backend.institution.service.DepartmentProgrammeService;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.service.StaffService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseCatalogService {

    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectAllocationRepository subjectAllocationRepository;
    private final SchemeRepository schemeRepository;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final SectionRepository sectionRepository;
    private final AcademicCalendarService academicCalendarService;
    private final StaffService staffService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public CourseCatalogService(
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            SubjectAllocationRepository subjectAllocationRepository,
            SchemeRepository schemeRepository,
            DepartmentProgrammeService departmentProgrammeService,
            SectionRepository sectionRepository,
            AcademicCalendarService academicCalendarService,
            StaffService staffService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.subjectAllocationRepository = subjectAllocationRepository;
        this.schemeRepository = schemeRepository;
        this.departmentProgrammeService = departmentProgrammeService;
        this.sectionRepository = sectionRepository;
        this.academicCalendarService = academicCalendarService;
        this.staffService = staffService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public Long createCourse(CourseRequest request) {
        Scheme scheme = schemeRepository.findById(request.schemeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEME_NOT_FOUND", "Scheme not found"));
        Department dept = departmentProgrammeService.requireDepartment(request.departmentId());
        if (!scopeSecurityService.canManageDepartment(dept.getId()) && !scopeSecurityService.has("VTU_SCHEME_CONFIGURE")) {
            throw new AccessDeniedException("Not authorized to create courses for department " + dept.getId());
        }
        String code = request.courseCode().trim().toUpperCase();
        if (courseRepository.existsBySchemeIdAndCourseCodeIgnoreCase(scheme.getId(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_COURSE_CODE", "Course code exists in scheme: " + code);
        }
        Course c = new Course();
        c.setScheme(scheme);
        c.setDepartment(dept);
        c.setCourseCode(code);
        c.setTitle(request.title().trim());
        c.setCourseType(request.courseType());
        Course saved = courseRepository.save(c);
        recordAudit("COURSE_CREATE", "Course", saved.getId(), "Created course " + code);
        return saved.getId();
    }

    @Transactional
    public Long createSubject(SubjectRequest request) {
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));
        Programme prog = departmentProgrammeService.requireProgramme(request.programmeId());
        if (!scopeSecurityService.canManageDepartment(prog.getDepartment().getId()) && !scopeSecurityService.has("VTU_SCHEME_CONFIGURE")) {
            throw new AccessDeniedException("Not authorized to create subjects for department " + prog.getDepartment().getId());
        }
        String code = request.subjectCode().trim().toUpperCase();
        if (subjectRepository.existsByProgrammeIdAndSemesterNumberAndSubjectCodeIgnoreCase(prog.getId(), request.semesterNumber(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_SUBJECT_CODE", "Subject code already exists in programme/semester");
        }
        Subject s = new Subject();
        s.setCourse(course);
        s.setProgramme(prog);
        s.setSemesterNumber(request.semesterNumber());
        s.setSubjectCode(code);
        s.setSubjectName(request.subjectName().trim());
        s.setCieMax(request.cieMax());
        s.setSeeMax(request.seeMax());
        s.setZeroCredit(request.zeroCredit());
        s.setActive(true);
        Subject saved = subjectRepository.save(s);
        recordAudit("SUBJECT_CREATE", "Subject", saved.getId(), "Created subject " + code);
        return saved.getId();
    }

    @Transactional
    public Long allocateSubjectFaculty(SubjectAllocationRequest request) {
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found"));
        Section section = sectionRepository.findById(request.sectionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
        if (!scopeSecurityService.canManageDepartment(section.getDepartment().getId())) {
            throw new AccessDeniedException("Not authorized to allocate faculty for department " + section.getDepartment().getId());
        }
        Employee emp = staffService.requireEmployee(request.employeeId());
        AcademicYear ay = academicCalendarService.requireAcademicYear(request.academicYearId());

        SubjectAllocation sa = new SubjectAllocation();
        sa.setSubject(subject);
        sa.setSection(section);
        sa.setEmployee(emp);
        sa.setAcademicYear(ay);
        sa.setAllocationRole(request.allocationRole());
        sa.setActive(true);
        sa.setAssignedBy(scopeSecurityService.requireCurrentUser().getUserId());
        SubjectAllocation saved = subjectAllocationRepository.save(sa);
        recordAudit("SUBJECT_FACULTY_ALLOCATE", "SubjectAllocation", saved.getId(),
                "Allocated " + emp.getEmployeeCode() + " to " + subject.getSubjectCode() + " Sec " + section.getSectionCode());
        return saved.getId();
    }

    private void recordAudit(String action, String entityType, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, entityType,
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }
}
