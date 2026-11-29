package tn.esprit.gbb.wallet.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.wallet.entity.WalletOperation;
public interface WalletOperationRepository extends JpaRepository<WalletOperation, Long> {
    Optional<WalletOperation> findByIdempotencyKey(String key);
    List<WalletOperation> findByWalletIdOrderByCreatedAtDesc(Long walletId);
    boolean existsByWalletId(Long walletId);
}
