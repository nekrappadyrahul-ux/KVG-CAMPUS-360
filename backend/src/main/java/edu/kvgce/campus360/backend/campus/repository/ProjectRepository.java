package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.Project;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProjectRepository extends JpaRepository<Project, Long> { List<Project> findByDepartmentIdAndAcademicYearId(Long departmentId, Long academicYearId); }
