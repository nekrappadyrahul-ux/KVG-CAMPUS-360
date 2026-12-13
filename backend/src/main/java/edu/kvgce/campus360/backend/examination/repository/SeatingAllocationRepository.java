package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.SeatingAllocation;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatingAllocationRepository extends JpaRepository<SeatingAllocation, Long> {
    List<SeatingAllocation> findByExaminationSessionIdAndExamDate(Long sessionId, LocalDate examDate);
    long countByExamRoomIdAndExamDateAndSessionSlot(Long examRoomId, LocalDate examDate, edu.kvgce.campus360.backend.examination.entity.SessionSlot slot);
}
