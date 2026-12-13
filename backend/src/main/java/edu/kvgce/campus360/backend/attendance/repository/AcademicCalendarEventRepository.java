package edu.kvgce.campus360.backend.attendance.repository;

import edu.kvgce.campus360.backend.attendance.entity.AcademicCalendarEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicCalendarEventRepository extends JpaRepository<AcademicCalendarEvent, Long> {
    List<AcademicCalendarEvent> findByCollegeIdAndAcademicYearIdOrderByEventDateAsc(Long collegeId, Long academicYearId);
}
