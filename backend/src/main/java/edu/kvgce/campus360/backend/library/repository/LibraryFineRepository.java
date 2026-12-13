package edu.kvgce.campus360.backend.library.repository;
import edu.kvgce.campus360.backend.library.entity.LibraryFine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LibraryFineRepository extends JpaRepository<LibraryFine, Long> { List<LibraryFine> findByUserId(Long userId); }
