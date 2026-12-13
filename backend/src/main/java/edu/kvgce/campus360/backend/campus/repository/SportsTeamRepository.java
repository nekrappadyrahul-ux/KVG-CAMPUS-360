package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.SportsTeam;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SportsTeamRepository extends JpaRepository<SportsTeam, Long> { List<SportsTeam> findBySportsEventId(Long sportsEventId); }
