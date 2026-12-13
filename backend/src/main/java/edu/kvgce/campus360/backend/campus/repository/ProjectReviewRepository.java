package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.ProjectReview;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProjectReviewRepository extends JpaRepository<ProjectReview, Long> { List<ProjectReview> findByProjectIdOrderByReviewDateDesc(Long projectId); }
