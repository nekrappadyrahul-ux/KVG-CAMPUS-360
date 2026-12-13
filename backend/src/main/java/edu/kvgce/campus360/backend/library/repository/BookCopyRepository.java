package edu.kvgce.campus360.backend.library.repository;
import edu.kvgce.campus360.backend.library.entity.BookCopy;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookCopyRepository extends JpaRepository<BookCopy, Long> { List<BookCopy> findByBookId(Long bookId); }
