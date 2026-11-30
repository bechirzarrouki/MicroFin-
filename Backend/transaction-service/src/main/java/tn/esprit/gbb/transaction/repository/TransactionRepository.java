package tn.esprit.gbb.transaction.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.transaction.entity.Transaction;
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByReference(String reference);
    List<Transaction> findByMerchantIdOrderByCreatedAtDesc(Long merchantId);
}
