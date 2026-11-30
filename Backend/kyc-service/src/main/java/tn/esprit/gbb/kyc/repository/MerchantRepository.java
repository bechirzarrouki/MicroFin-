package tn.esprit.gbb.kyc.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.kyc.entity.Merchant;
public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    Optional<Merchant> findByNationalId(String nationalId);
    Optional<Merchant> findByEmail(String email);
    Optional<Merchant> findByKeycloakUserId(String keycloakUserId);
}
