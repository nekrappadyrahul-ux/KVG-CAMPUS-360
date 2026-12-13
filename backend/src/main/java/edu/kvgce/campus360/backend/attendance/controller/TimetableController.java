package edu.kvgce.campus360.backend.attendance.controller;

import edu.kvgce.campus360.backend.attendance.dto.CalendarEventRequest;
import edu.kvgce.campus360.backend.attendance.dto.TimetableSlotRequest;
import edu.kvgce.campus360.backend.attendance.dto.TimetableSlotResponse;
import edu.kvgce.campus360.backend.attendance.entity.AcademicCalendarEvent;
import edu.kvgce.campus360.backend.attendance.service.TimetableService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/timetable")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @PostMapping("/slots")
    @PreAuthorize("@perm.has('DEPARTMENT_MANAGE_ALL') or @perm.has('DEPARTMENT_MANAGE_OWN') or @perm.has('COLLEGE_MANAGE')")
    public ResponseEntity<TimetableSlotResponse> createSlot(@Valid @RequestBody TimetableSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(timetableService.createSlot(request));
    }

    @GetMapping("/sections/{sectionId}")
    @PreAuthorize("isAuthenticated()")
    public List<TimetableSlotResponse> sectionTimetable(@org.springframework.web.bind.annotation.PathVariable Long sectionId) {
        return timetableService.getSectionTimetable(sectionId);
    }

    @GetMapping("/faculty/{employeeId}")
    @PreAuthorize("isAuthenticated()")
    public List<TimetableSlotResponse> facultyTimetable(@org.springframework.web.bind.annotation.PathVariable Long employeeId) {
        return timetableService.getFacultyTimetable(employeeId);
    }

    @PostMapping("/calendar-events")
    @PreAuthorize("@perm.has('COLLEGE_MANAGE') or @perm.has('DEPARTMENT_MANAGE_ALL')")
    public ResponseEntity<AcademicCalendarEvent> createCalendarEvent(@Valid @RequestBody CalendarEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(timetableService.createCalendarEvent(request));
    }

    @GetMapping("/calendar-events")
    @PreAuthorize("isAuthenticated()")
    public List<AcademicCalendarEvent> listCalendarEvents(
            @RequestParam Long collegeId,
            @RequestParam Long academicYearId
    ) {
        return timetableService.listCalendarEvents(collegeId, academicYearId);
    }
}
