package tn.esprit.gbb.loan.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.loan.dto.LoanProductRequest;
import tn.esprit.gbb.loan.dto.LoanProductResponse;
import tn.esprit.gbb.loan.entity.LoanProduct;
import tn.esprit.gbb.loan.repository.LoanProductRepository;
import tn.esprit.gbb.loan.repository.LoanRepository;

@Service
@Transactional(readOnly = true)
public class LoanProductService {
    private final LoanProductRepository products;
    private final LoanRepository loans;

    public LoanProductService(LoanProductRepository products, LoanRepository loans) {
        this.products = products;
        this.loans = loans;
    }

    public List<LoanProductResponse> list() {
        return products.findAllByOrderByIdAsc().stream().map(LoanProductResponse::from).toList();
    }

    public LoanProductResponse get(Long id) {
        return LoanProductResponse.from(require(id));
    }

    @Transactional
    public LoanProductResponse create(LoanProductRequest request) {
        validateRange(request.minAmount(), request.maxAmount());
        String code = normalizeCode(request.code());
        if (products.findByCode(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product code already exists");
        }
        LoanProduct product = new LoanProduct(code, request.name().trim(), request.minAmount(),
            request.maxAmount(), request.repaymentRate(), request.active());
        return LoanProductResponse.from(products.save(product));
    }

    @Transactional
    public LoanProductResponse update(Long id, LoanProductRequest request) {
        validateRange(request.minAmount(), request.maxAmount());
        LoanProduct product = require(id);
        String code = normalizeCode(request.code());
        products.findByCode(code).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product code already exists");
        });
        product.update(code, request.name().trim(), request.minAmount(), request.maxAmount(),
            request.repaymentRate(), request.active());
        return LoanProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        LoanProduct product = require(id);
        if (loans.existsByProductId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product has loan applications");
        }
        products.delete(product);
    }

    public LoanProduct requireActive(Long id) {
        LoanProduct product = require(id);
        if (!product.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product is inactive");
        }
        return product;
    }

    private LoanProduct require(Long id) {
        return products.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan product not found"));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static void validateRange(BigDecimal min, BigDecimal max) {
        if (min.compareTo(max) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minAmount exceeds maxAmount");
        }
    }
}
