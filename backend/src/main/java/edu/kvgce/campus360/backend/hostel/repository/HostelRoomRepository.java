package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.HostelRoom;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelRoomRepository extends JpaRepository<HostelRoom, Long> { List<HostelRoom> findByHostelBlockIdAndActiveTrue(Long blockId); }
