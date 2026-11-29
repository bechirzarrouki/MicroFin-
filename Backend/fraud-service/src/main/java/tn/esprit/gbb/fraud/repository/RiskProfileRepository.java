package tn.esprit.gbb.fraud.repository;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.fraud.entity.RiskProfile;
public interface RiskProfileRepository extends MongoRepository<RiskProfile, String> {
    Optional<RiskProfile> findByMerchantId(Long merchantId);
}
