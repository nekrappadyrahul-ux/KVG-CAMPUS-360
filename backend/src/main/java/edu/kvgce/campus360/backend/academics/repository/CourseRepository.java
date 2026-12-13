package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsBySchemeIdAndCourseCodeIgnoreCase(Long schemeId, String courseCode);
}
