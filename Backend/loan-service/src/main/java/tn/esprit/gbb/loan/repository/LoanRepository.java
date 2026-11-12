package tn.esprit.gbb.loan.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.loan.entity.Loan;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByMerchantIdOrderByRequestedAtDesc(Long merchantId);
    boolean existsByProductId(Long productId);
}
