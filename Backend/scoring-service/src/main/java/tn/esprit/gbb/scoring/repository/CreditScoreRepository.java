package tn.esprit.gbb.scoring.repository;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.scoring.entity.CreditScore;
public interface CreditScoreRepository extends MongoRepository<CreditScore, String> {
    Optional<CreditScore> findByMerchantId(Long merchantId);
}
