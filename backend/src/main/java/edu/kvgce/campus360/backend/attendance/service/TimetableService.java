package edu.kvgce.campus360.backend.attendance.service;

import edu.kvgce.campus360.backend.academics.entity.Subject;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.attendance.dto.CalendarEventRequest;
import edu.kvgce.campus360.backend.attendance.dto.TimetableSlotRequest;
import edu.kvgce.campus360.backend.attendance.dto.TimetableSlotResponse;
import edu.kvgce.campus360.backend.attendance.entity.AcademicCalendarEvent;
import edu.kvgce.campus360.backend.attendance.entity.TimetableSlot;
import edu.kvgce.campus360.backend.attendance.repository.AcademicCalendarEventRepository;
import edu.kvgce.campus360.backend.attendance.repository.TimetableSlotRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.Classroom;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Laboratory;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.entity.Semester;
import edu.kvgce.campus360.backend.institution.repository.ClassroomRepository;
import edu.kvgce.campus360.backend.institution.repository.LaboratoryRepository;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.institution.service.AcademicCalendarService;
import edu.kvgce.campus360.backend.institution.service.CollegeStructureService;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.staff.entity.Employee;
import edu.kvgce.campus360.backend.staff.service.StaffService;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimetableService {

    private final TimetableSlotRepository timetableSlotRepository;
    private final AcademicCalendarEventRepository calendarEventRepository;
    private final AcademicCalendarService academicCalendarService;
    private final CollegeStructureService collegeStructureService;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final LaboratoryRepository laboratoryRepository;
    private final StaffService staffService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public TimetableService(
            TimetableSlotRepository timetableSlotRepository,
            AcademicCalendarEventRepository calendarEventRepository,
            AcademicCalendarService academicCalendarService,
            CollegeStructureService collegeStructureService,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            SubjectRepository subjectRepository,
            ClassroomRepository classroomRepository,
            LaboratoryRepository laboratoryRepository,
            StaffService staffService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService
    ) {
        this.timetableSlotRepository = timetableSlotRepository;
        this.calendarEventRepository = calendarEventRepository;
        this.academicCalendarService = academicCalendarService;
        this.collegeStructureService = collegeStructureService;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.laboratoryRepository = laboratoryRepository;
        this.staffService = staffService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public TimetableSlotResponse createSlot(TimetableSlotRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "End time must be after start time");
        }
        Section section = sectionRepository.findById(request.sectionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
        if (!scopeSecurityService.canManageDepartment(section.getDepartment().getId())) {
            throw new AccessDeniedException("Not authorized to schedule timetable for department " + section.getDepartment().getId());
        }
        AcademicYear ay = academicCalendarService.requireAcademicYear(request.academicYearId());
        Semester sem = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SEMESTER_NOT_FOUND", "Semester not found"));
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBJECT_NOT_FOUND", "Subject not found"));
        Employee faculty = staffService.requireEmployee(request.facultyEmployeeId());
        Classroom room = request.classroomId() != null
                ? classroomRepository.findById(request.classroomId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CLASSROOM_NOT_FOUND", "Classroom not found"))
                : null;
        Laboratory lab = request.laboratoryId() != null
                ? laboratoryRepository.findById(request.laboratoryId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LABORATORY_NOT_FOUND", "Laboratory not found"))
                : null;

        List<TimetableSlot> sameDaySlots = timetableSlotRepository
                .findByAcademicYearIdAndSemesterIdAndDayOfWeekAndActiveTrue(
                        ay.getId(), sem.getId(), request.dayOfWeek());

        for (TimetableSlot existing : sameDaySlots) {
            if (!overlaps(existing.getStartTime(), existing.getEndTime(), request.startTime(), request.endTime())) {
                continue;
            }
            if (existing.getFaculty().getId().equals(faculty.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "FACULTY_TIMETABLE_CLASH",
                        "Faculty already scheduled during this time slot");
            }
            if (existing.getSection().getId().equals(section.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "SECTION_TIMETABLE_CLASH",
                        "Section already has a class scheduled during this time slot");
            }
            if (room != null && existing.getClassroom() != null && existing.getClassroom().getId().equals(room.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "ROOM_TIMETABLE_CLASH",
                        "Classroom already booked during this time slot");
            }
            if (lab != null && existing.getLaboratory() != null && existing.getLaboratory().getId().equals(lab.getId())) {
                throw new ApiException(HttpStatus.CONFLICT, "LAB_TIMETABLE_CLASH",
                        "Laboratory already booked during this time slot");
            }
        }

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        TimetableSlot slot = new TimetableSlot();
        slot.setAcademicYear(ay);
        slot.setSemester(sem);
        slot.setSection(section);
        slot.setSubject(subject);
        slot.setFaculty(faculty);
        slot.setClassroom(room);
        slot.setLaboratory(lab);
        slot.setDayOfWeek(request.dayOfWeek());
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        slot.setSlotType(request.slotType());
        slot.setActive(true);
        slot.setCreatedBy(actor.getUserId());
        TimetableSlot saved = timetableSlotRepository.save(slot);

        auditService.record(actor.getUserId(), actor.getUsername(), "TIMETABLE_SLOT_CREATE", "TimetableSlot",
                String.valueOf(saved.getId()), null, null,
                "Scheduled " + subject.getSubjectCode() + " for section " + section.getSectionCode() + " on " + request.dayOfWeek(),
                "COMPLETED", null, null, null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TimetableSlotResponse> getSectionTimetable(Long sectionId) {
        return timetableSlotRepository.findBySectionIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(sectionId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableSlotResponse> getFacultyTimetable(Long facultyEmployeeId) {
        return timetableSlotRepository.findByFacultyIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(facultyEmployeeId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AcademicCalendarEvent createCalendarEvent(CalendarEventRequest request) {
        College college = collegeStructureService.requireCollege(request.collegeId());
        AcademicYear ay = academicCalendarService.requireAcademicYear(request.academicYearId());
        AcademicCalendarEvent ev = new AcademicCalendarEvent();
        ev.setCollege(college);
        ev.setAcademicYear(ay);
        ev.setEventDate(request.eventDate());
        ev.setTitle(request.title().trim());
        ev.setEventType(request.eventType());
        ev.setDescription(request.description());
        ev.setCreatedBy(scopeSecurityService.requireCurrentUser().getUserId());
        return calendarEventRepository.save(ev);
    }

    @Transactional(readOnly = true)
    public List<AcademicCalendarEvent> listCalendarEvents(Long collegeId, Long academicYearId) {
        return calendarEventRepository.findByCollegeIdAndAcademicYearIdOrderByEventDateAsc(collegeId, academicYearId);
    }

    static boolean overlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    private TimetableSlotResponse toResponse(TimetableSlot t) {
        return new TimetableSlotResponse(
                t.getId(),
                t.getAcademicYear().getId(),
                t.getSemester().getId(),
                t.getSection().getId(),
                t.getSection().getSectionCode(),
                t.getSubject().getId(),
                t.getSubject().getSubjectCode(),
                t.getSubject().getSubjectName(),
                t.getFaculty().getId(),
                t.getFaculty().getFullName(),
                t.getClassroom() != null ? t.getClassroom().getId() : null,
                t.getClassroom() != null ? t.getClassroom().getRoomCode() : null,
                t.getLaboratory() != null ? t.getLaboratory().getId() : null,
                t.getLaboratory() != null ? t.getLaboratory().getCode() : null,
                t.getDayOfWeek(),
                t.getStartTime(),
                t.getEndTime(),
                t.getSlotType()
        );
    }
}
