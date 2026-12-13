package edu.kvgce.campus360.backend.attendance.repository;

import edu.kvgce.campus360.backend.attendance.entity.AttendanceRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    Optional<AttendanceRecord> findByClassSessionIdAndStudentId(Long classSessionId, Long studentId);
    List<AttendanceRecord> findByClassSessionId(Long classSessionId);

    @Query("""
            SELECT ar FROM AttendanceRecord ar
            JOIN FETCH ar.classSession cs
            JOIN FETCH cs.subject subj
            WHERE ar.student.id = :studentId
              AND (:semesterId IS NULL OR cs.semester.id = :semesterId)
              AND (:subjectId IS NULL OR subj.id = :subjectId)
            """)
    List<AttendanceRecord> findStudentRecords(
            @Param("studentId") Long studentId,
            @Param("semesterId") Long semesterId,
            @Param("subjectId") Long subjectId
    );
}
