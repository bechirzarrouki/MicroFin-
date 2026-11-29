package tn.esprit.gbb.wallet.repository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.gbb.wallet.entity.Wallet;
public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByMerchantId(Long merchantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id = :id")
    Optional<Wallet> findLockedById(Long id);
}
