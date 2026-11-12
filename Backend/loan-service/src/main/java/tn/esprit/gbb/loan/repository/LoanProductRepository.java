package tn.esprit.gbb.loan.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.gbb.loan.entity.LoanProduct;

public interface LoanProductRepository extends JpaRepository<LoanProduct, Long> {
    List<LoanProduct> findAllByOrderByIdAsc();
    Optional<LoanProduct> findByCode(String code);
}
