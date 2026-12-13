package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.SportsEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SportsEventRepository extends JpaRepository<SportsEvent, Long> { List<SportsEvent> findByCollegeIdOrderByEventDateDesc(Long collegeId); }
