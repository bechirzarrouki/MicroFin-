package tn.esprit.gbb.fraud.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.fraud.entity.FraudAlert;
public interface FraudAlertRepository extends MongoRepository<FraudAlert, String> {
    List<FraudAlert> findByMerchantIdOrderByCreatedAtDesc(Long merchantId);
}
