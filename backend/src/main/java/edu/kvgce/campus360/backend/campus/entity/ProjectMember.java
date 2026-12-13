package edu.kvgce.campus360.backend.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "project_members")
@IdClass(ProjectMember.ProjectMemberId.class)
public class ProjectMember {

    @Id
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Id
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public static class ProjectMemberId implements Serializable {
        private Long projectId;
        private Long studentId;

        public ProjectMemberId() {}
        public ProjectMemberId(Long projectId, Long studentId) {
            this.projectId = projectId;
            this.studentId = studentId;
        }
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ProjectMemberId that)) return false;
            return Objects.equals(projectId, that.projectId) && Objects.equals(studentId, that.studentId);
        }
        @Override
        public int hashCode() { return Objects.hash(projectId, studentId); }
    }
}
