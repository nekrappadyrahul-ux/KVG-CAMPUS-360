package edu.kvgce.campus360.backend.library.repository;
import edu.kvgce.campus360.backend.library.entity.Book;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findByCollegeIdAndTitleContainingIgnoreCase(Long collegeId, String title);
    List<Book> findByCollegeId(Long collegeId);
}
