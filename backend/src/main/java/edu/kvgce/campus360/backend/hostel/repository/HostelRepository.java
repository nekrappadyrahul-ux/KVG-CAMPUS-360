package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.Hostel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelRepository extends JpaRepository<Hostel, Long> { List<Hostel> findByCollegeIdAndActiveTrue(Long collegeId); }
