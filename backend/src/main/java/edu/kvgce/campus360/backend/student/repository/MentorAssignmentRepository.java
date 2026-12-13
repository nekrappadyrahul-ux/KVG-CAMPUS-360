package edu.kvgce.campus360.backend.student.repository;

import edu.kvgce.campus360.backend.student.entity.MentorAssignment;
import edu.kvgce.campus360.backend.student.entity.MentorAssignmentType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorAssignmentRepository extends JpaRepository<MentorAssignment, Long> {
    List<MentorAssignment> findByStudentIdAndActiveTrue(Long studentId);
    List<MentorAssignment> findByStudentIdAndAssignmentTypeAndActiveTrue(Long studentId, MentorAssignmentType type);
    List<MentorAssignment> findByMentorIdAndActiveTrue(Long mentorEmployeeId);
    List<MentorAssignment> findByMentorUserIdAndActiveTrue(Long mentorUserId);
    boolean existsByStudentIdAndMentorUserIdAndActiveTrue(Long studentId, Long mentorUserId);
    long countByMentorIdAndActiveTrue(Long mentorEmployeeId);
}
