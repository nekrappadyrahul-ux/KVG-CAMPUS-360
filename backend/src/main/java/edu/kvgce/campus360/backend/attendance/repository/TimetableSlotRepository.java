package edu.kvgce.campus360.backend.attendance.repository;

import edu.kvgce.campus360.backend.attendance.entity.TimetableSlot;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {
    List<TimetableSlot> findByAcademicYearIdAndSemesterIdAndDayOfWeekAndActiveTrue(
            Long academicYearId, Long semesterId, DayOfWeek dayOfWeek);
    List<TimetableSlot> findBySectionIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long sectionId);
    List<TimetableSlot> findByFacultyIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long facultyEmployeeId);
}
