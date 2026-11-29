package tn.esprit.gbb.kyc.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.kyc.entity.KycDocument;
public interface KycDocumentRepository extends JpaRepository<KycDocument, Long> {
    List<KycDocument> findByMerchantIdOrderByUploadedAtDesc(Long merchantId);
    void deleteByMerchantId(Long merchantId);
}
