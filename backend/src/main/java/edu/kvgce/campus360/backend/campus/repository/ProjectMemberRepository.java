package edu.kvgce.campus360.backend.campus.repository;
import edu.kvgce.campus360.backend.campus.entity.ProjectMember;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMember.ProjectMemberId> {
    List<ProjectMember> findByProjectId(Long projectId);
    List<ProjectMember> findByStudentId(Long studentId);
}
