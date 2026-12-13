package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.HostelAllocation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelAllocationRepository extends JpaRepository<HostelAllocation, Long> {
    Optional<HostelAllocation> findByStudentIdAndActiveTrue(Long studentId);
    List<HostelAllocation> findByActiveTrue();
}
