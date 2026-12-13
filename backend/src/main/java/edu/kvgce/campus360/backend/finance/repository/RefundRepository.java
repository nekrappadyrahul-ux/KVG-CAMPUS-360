package edu.kvgce.campus360.backend.finance.repository;

import edu.kvgce.campus360.backend.finance.entity.Refund;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByPaymentId(Long paymentId);
}
