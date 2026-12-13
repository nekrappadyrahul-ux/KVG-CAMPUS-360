package edu.kvgce.campus360.backend.hostel.repository;
import edu.kvgce.campus360.backend.hostel.entity.HostelBed;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HostelBedRepository extends JpaRepository<HostelBed, Long> {
    List<HostelBed> findByHostelRoomId(Long roomId);
    long countByOccupiedTrue();
    long countByOccupiedFalse();
}
