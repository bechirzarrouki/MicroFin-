package tn.esprit.gbb.loan.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.loan.entity.Repayment;
public interface RepaymentRepository extends JpaRepository<Repayment, Long> {
    Optional<Repayment> findByIdempotencyKey(String key);
    List<Repayment> findByLoanIdOrderByCreatedAtDesc(Long loanId);
}
