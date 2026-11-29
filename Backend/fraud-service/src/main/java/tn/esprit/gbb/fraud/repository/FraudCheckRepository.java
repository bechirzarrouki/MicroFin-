package tn.esprit.gbb.fraud.repository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.fraud.entity.FraudCheck;
public interface FraudCheckRepository extends MongoRepository<FraudCheck, String> {
    Optional<FraudCheck> findByTransactionRef(String transactionRef);
    long countByMerchantIdAndCheckedAtAfter(Long merchantId, Instant after);
    List<FraudCheck> findByMerchantIdOrderByCheckedAtDesc(Long merchantId);
}
