package edu.kvgce.campus360.backend.attendance.repository;

import edu.kvgce.campus360.backend.attendance.entity.AttendanceApproval;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceApprovalRepository extends JpaRepository<AttendanceApproval, Long> {}
