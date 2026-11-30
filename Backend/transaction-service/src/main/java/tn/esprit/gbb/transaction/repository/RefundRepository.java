package tn.esprit.gbb.transaction.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.gbb.transaction.entity.Refund;
public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findByIdempotencyKey(String key);
    List<Refund> findByTransactionIdOrderByCreatedAtDesc(Long transactionId);
    @Query("select sum(r.amount) from Refund r where r.transactionId = :transactionId and r.status = 'DONE'")
    java.math.BigDecimal refundedAmount(Long transactionId);
}
