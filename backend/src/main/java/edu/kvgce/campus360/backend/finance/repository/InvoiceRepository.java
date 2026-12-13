package edu.kvgce.campus360.backend.finance.repository;

import edu.kvgce.campus360.backend.finance.entity.Invoice;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
