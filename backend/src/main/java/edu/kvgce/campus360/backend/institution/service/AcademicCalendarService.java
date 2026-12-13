package edu.kvgce.campus360.backend.institution.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.dto.AcademicYearRequest;
import edu.kvgce.campus360.backend.institution.dto.AcademicYearResponse;
import edu.kvgce.campus360.backend.institution.dto.SectionRequest;
import edu.kvgce.campus360.backend.institution.dto.SectionResponse;
import edu.kvgce.campus360.backend.institution.dto.SemesterRequest;
import edu.kvgce.campus360.backend.institution.dto.SemesterResponse;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.entity.SemesterStatus;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicCalendarService {

    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final CollegeStructureService collegeStructureService;
    private final DepartmentProgrammeService departmentProgrammeService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public AcademicCalendarService(
            AcademicYearRepository academicYearRepository,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            CollegeStructureService collegeStructureService,
            DepartmentProgrammeService departmentProgrammeService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.collegeStructureService = collegeStructureService;
        this.departmentProgrammeService = departmentProgrammeService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<AcademicYearResponse> listAcademicYears(Long collegeId, Pageable pageable) {
        return academicYearRepository.findByCollegeIdOrderByStartDateDesc(collegeId, pageable)
                .map(this::toAcademicYearResponse);
    }

    @Transactional
    public AcademicYearResponse createAcademicYear(AcademicYearRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        if (!request.endDate().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Academic year end date must be after start date");
        }
        String label = request.yearLabel().trim();
        if (academicYearRepository.existsByCollegeIdAndYearLabelIgnoreCase(college.getId(), label)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_ACADEMIC_YEAR", "Academic year already exists: " + label);
        }
        if (request.current()) {
            clearCurrentFlag(college.getId());
        }
        AcademicYear ay = new AcademicYear();
        ay.setCollege(college);
        ay.setYearLabel(label);
        ay.setStartDate(request.startDate());
        ay.setEndDate(request.endDate());
        ay.setCurrent(request.current());
        AcademicYear saved = academicYearRepository.save(ay);
        recordAudit("ACADEMIC_YEAR_CREATE", "AcademicYear", saved.getId(), "Created academic year " + saved.getYearLabel());
        return toAcademicYearResponse(saved);
    }

    @Transactional
    public AcademicYearResponse setCurrentAcademicYear(Long id) {
        AcademicYear ay = requireAcademicYear(id);
        clearCurrentFlag(ay.getCollege().getId());
        ay.setCurrent(true);
        AcademicYear saved = academicYearRepository.save(ay);
        recordAudit("ACADEMIC_YEAR_SET_CURRENT", "AcademicYear", saved.getId(), "Marked current academic year " + saved.getYearLabel());
        return toAcademicYearResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<SemesterResponse> listSemesters(Long academicYearId, Long programmeId, Pageable pageable) {
        if (programmeId != null) {
            return semesterRepository.findByProgrammeId(programmeId, pageable).map(this::toSemesterResponse);
        }
        return semesterRepository.findByAcademicYearId(academicYearId, pageable).map(this::toSemesterResponse);
    }

    @Transactional
    public SemesterResponse createSemester(SemesterRequest request) {
        AcademicYear ay = requireAcademicYear(request.academicYearId());
        Programme prog = departmentProgrammeService.requireProgramme(request.programmeId());
        if (!ay.getCollege().getId().equals(prog.getCollege().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Academic year and programme belong to different colleges");
        }
        if (request.semesterNumber() < 1 || request.semesterNumber() > prog.getTotalSemesters()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEMESTER_NUMBER",
                    "Semester number must be between 1 and " + prog.getTotalSemesters());
        }
        if (request.startDate() != null && request.endDate() != null && !request.endDate().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Semester end date must be after start date");
        }
        if (semesterRepository.existsByAcademicYearIdAndProgrammeIdAndSemesterNumber(
                ay.getId(), prog.getId(), request.semesterNumber())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_SEMESTER",
                    "Semester " + request.semesterNumber() + " already exists for programme in academic year");
        }

        Semester sem = new Semester();
        sem.setAcademicYear(ay);
        sem.setProgramme(prog);
        sem.setSemesterNumber(request.semesterNumber());
        sem.setTermType(request.termType());
        sem.setStartDate(request.startDate());
        sem.setEndDate(request.endDate());
        sem.setStatus(request.status() != null ? request.status() : SemesterStatus.PLANNED);
        Semester saved = semesterRepository.save(sem);
        recordAudit("SEMESTER_CREATE", "Semester", saved.getId(),
                "Created semester " + saved.getSemesterNumber() + " for programme " + prog.getCode());
        return toSemesterResponse(saved);
    }

    @Transactional
    public SemesterResponse updateSemesterStatus(Long id, SemesterStatus status) {
        Semester sem = semesterRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND", "Semester not found: " + id));
        sem.setStatus(status);
        Semester saved = semesterRepository.save(sem);
        recordAudit("SEMESTER_STATUS_UPDATE", "Semester", saved.getId(), "Updated semester status to " + status);
        return toSemesterResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<SectionResponse> listSectionsByDepartment(Long departmentId, Pageable pageable) {
        return sectionRepository.findByDepartmentId(departmentId, pageable).map(this::toSectionResponse);
    }

    @Transactional
    public SectionResponse createSection(SectionRequest request) {
        Department dept = departmentProgrammeService.requireDepartment(request.departmentId());
        if (!scopeSecurityService.canManageDepartment(dept.getId())) {
            throw new AccessDeniedException("Not authorized to manage sections in department " + dept.getId());
        }
        Programme prog = departmentProgrammeService.requireProgramme(request.programmeId());
        if (!prog.getDepartment().getId().equals(dept.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PROGRAMME_DEPARTMENT_MISMATCH", "Programme does not belong to department");
        }
        AcademicYear ay = requireAcademicYear(request.academicYearId());
        if (!ay.getCollege().getId().equals(dept.getCollege().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "COLLEGE_MISMATCH", "Academic year does not belong to department college");
        }
        if (request.semesterNumber() < 1 || request.semesterNumber() > prog.getTotalSemesters()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEMESTER_NUMBER",
                    "Semester number must be between 1 and " + prog.getTotalSemesters());
        }
        String code = request.sectionCode().trim().toUpperCase();
        if (sectionRepository.existsByDepartmentIdAndProgrammeIdAndAcademicYearIdAndSemesterNumberAndSectionCodeIgnoreCase(
                dept.getId(), prog.getId(), ay.getId(), request.semesterNumber(), code)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_SECTION", "Section already exists: " + code);
        }

        Section sec = new Section();
        sec.setDepartment(dept);
        sec.setProgramme(prog);
        sec.setAcademicYear(ay);
        sec.setSemesterNumber(request.semesterNumber());
        sec.setSectionCode(code);
        sec.setBatchLabel(request.batchLabel());
        sec.setActive(true);
        Section saved = sectionRepository.save(sec);
        recordAudit("SECTION_CREATE", "Section", saved.getId(), "Created section " + saved.getSectionCode());
        return toSectionResponse(saved);
    }

    private void clearCurrentFlag(Long collegeId) {
        List<AcademicYear> currentYears = academicYearRepository.findByCollegeIdAndCurrentTrue(collegeId);
        for (AcademicYear existing : currentYears) {
            existing.setCurrent(false);
        }
        academicYearRepository.saveAll(currentYears);
    }

    public AcademicYear requireAcademicYear(Long id) {
        return academicYearRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACADEMIC_YEAR_NOT_FOUND", "Academic year not found: " + id));
    }

    private void recordAudit(String action, String entityType, Long entityId, String reason) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        auditService.record(actor.getUserId(), actor.getUsername(), action, entityType,
                String.valueOf(entityId), null, null, reason, "COMPLETED", null, null, null);
    }

    private AcademicYearResponse toAcademicYearResponse(AcademicYear ay) {
        return new AcademicYearResponse(ay.getId(), ay.getCollege().getId(), ay.getYearLabel(),
                ay.getStartDate(), ay.getEndDate(), ay.isCurrent());
    }

    private SemesterResponse toSemesterResponse(Semester s) {
        return new SemesterResponse(s.getId(), s.getAcademicYear().getId(), s.getAcademicYear().getYearLabel(),
                s.getProgramme().getId(), s.getProgramme().getCode(), s.getSemesterNumber(),
                s.getTermType(), s.getStartDate(), s.getEndDate(), s.getStatus());
    }

    private SectionResponse toSectionResponse(Section s) {
        return new SectionResponse(s.getId(), s.getDepartment().getId(), s.getDepartment().getCode(),
                s.getProgramme().getId(), s.getProgramme().getCode(), s.getAcademicYear().getId(),
                s.getAcademicYear().getYearLabel(), s.getSemesterNumber(), s.getSectionCode(),
                s.getBatchLabel(), s.isActive());
    }
}
