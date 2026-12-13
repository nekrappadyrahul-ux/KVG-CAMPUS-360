package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.HostelComplaint;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelComplaintRepository extends JpaRepository<HostelComplaint, Long> {
    List<HostelComplaint> findByHostelIdOrderByCreatedAtDesc(Long hostelId);
}
