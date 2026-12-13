package edu.kvgce.campus360.backend.examination.repository;

import edu.kvgce.campus360.backend.examination.entity.HallTicket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HallTicketRepository extends JpaRepository<HallTicket, Long> {
    Optional<HallTicket> findByExaminationSessionIdAndStudentId(Long sessionId, Long studentId);
    List<HallTicket> findByStudentIdOrderByIssuedAtDesc(Long studentId);
}
