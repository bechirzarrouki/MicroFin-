package tn.esprit.gbb.loan.repository;

import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import tn.esprit.gbb.loan.entity.Loan;
import tn.esprit.gbb.loan.entity.LoanStatus;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByMerchantIdOrderByRequestedAtDesc(Long merchantId);
    boolean existsByProductId(Long productId);
    boolean existsByMerchantIdAndStatusIn(Long merchantId, Collection<LoanStatus> statuses);
    List<Loan> findByMerchantIdAndStatusInOrderByRequestedAtAsc(Long merchantId, Collection<LoanStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    java.util.Optional<Loan> findLockedById(Long id);
}
