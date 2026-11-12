package tn.esprit.gbb.loan.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.loan.dto.LoanRequest;
import tn.esprit.gbb.loan.dto.LoanResponse;
import tn.esprit.gbb.loan.entity.Loan;
import tn.esprit.gbb.loan.entity.LoanProduct;
import tn.esprit.gbb.loan.entity.LoanStatus;
import tn.esprit.gbb.loan.repository.LoanRepository;

@Service
@Transactional(readOnly = true)
public class LoanApplicationService {
    private final LoanRepository loans;
    private final LoanProductService products;

    public LoanApplicationService(LoanRepository loans, LoanProductService products) {
        this.loans = loans;
        this.products = products;
    }

    public List<LoanResponse> list(Long merchantId) {
        List<Loan> result = merchantId == null ? loans.findAll()
            : loans.findByMerchantIdOrderByRequestedAtDesc(merchantId);
        return result.stream().map(LoanResponse::from).toList();
    }

    public LoanResponse get(Long id) {
        return LoanResponse.from(require(id));
    }

    @Transactional
    public LoanResponse create(LoanRequest request) {
        LoanProduct product = products.requireActive(request.productId());
        validateAmount(request.requestedAmount(), product);
        Loan loan = new Loan(request.merchantId(), request.walletId(), product.getId(),
            request.requestedAmount(), product.getRepaymentRate(), request.dueDate());
        return LoanResponse.from(loans.save(loan));
    }

    @Transactional
    public LoanResponse update(Long id, LoanRequest request) {
        Loan loan = require(id);
        requirePending(loan);
        if (!loan.getMerchantId().equals(request.merchantId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot change loan merchant");
        }
        LoanProduct product = products.requireActive(request.productId());
        validateAmount(request.requestedAmount(), product);
        loan.revise(request.walletId(), product.getId(), request.requestedAmount(),
            product.getRepaymentRate(), request.dueDate());
        return LoanResponse.from(loan);
    }

    @Transactional
    public void delete(Long id) {
        Loan loan = require(id);
        requirePending(loan);
        loans.delete(loan);
    }

    private Loan require(Long id) {
        return loans.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found"));
    }

    private static void requirePending(Loan loan) {
        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending loans can change");
        }
    }

    private static void validateAmount(BigDecimal amount, LoanProduct product) {
        if (amount.compareTo(product.getMinAmount()) < 0 || amount.compareTo(product.getMaxAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount outside product range");
        }
    }
}
