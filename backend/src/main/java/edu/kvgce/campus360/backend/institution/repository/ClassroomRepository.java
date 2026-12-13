package edu.kvgce.campus360.backend.institution.repository;

import edu.kvgce.campus360.backend.institution.entity.Classroom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    boolean existsByCollegeIdAndRoomCodeIgnoreCase(Long collegeId, String roomCode);
    Page<Classroom> findByCollegeId(Long collegeId, Pageable pageable);
}
