package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.Placement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PlacementRepository extends JpaRepository<Placement, Long> { List<Placement> findByAcademicYearIdOrderByDriveDateDesc(Long academicYearId); }
