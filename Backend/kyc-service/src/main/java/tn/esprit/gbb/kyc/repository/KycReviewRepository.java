package tn.esprit.gbb.kyc.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.kyc.entity.KycReview;
public interface KycReviewRepository extends JpaRepository<KycReview, Long> {
    List<KycReview> findByMerchantIdOrderByReviewedAtDesc(Long merchantId);
    void deleteByMerchantId(Long merchantId);
}
