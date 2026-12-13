package edu.kvgce.campus360.backend.finance.repository;

import edu.kvgce.campus360.backend.finance.entity.Receipt;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    Optional<Receipt> findByPaymentId(Long paymentId);
}
