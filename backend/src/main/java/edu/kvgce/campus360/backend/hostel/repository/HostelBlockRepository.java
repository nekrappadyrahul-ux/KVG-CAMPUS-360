package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.HostelBlock;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelBlockRepository extends JpaRepository<HostelBlock, Long> { List<HostelBlock> findByHostelId(Long hostelId); }
