package tn.esprit.gbb.loan.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.loan.entity.LoanDecision;
public interface LoanDecisionRepository extends JpaRepository<LoanDecision, Long> {
    Optional<LoanDecision> findByLoanId(Long loanId);
}
