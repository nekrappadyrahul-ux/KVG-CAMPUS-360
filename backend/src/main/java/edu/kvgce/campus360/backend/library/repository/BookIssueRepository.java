package edu.kvgce.campus360.backend.library.repository;
import edu.kvgce.campus360.backend.library.entity.BookIssue;
import edu.kvgce.campus360.backend.library.entity.BookIssue.IssueStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookIssueRepository extends JpaRepository<BookIssue, Long> {
    List<BookIssue> findByBorrowerIdOrderByIssueDateDesc(Long borrowerUserId);
    long countByStatusAndDueDateBefore(IssueStatus status, LocalDate date);
}
