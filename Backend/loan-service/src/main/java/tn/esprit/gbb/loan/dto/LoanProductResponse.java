package tn.esprit.gbb.loan.dto;

import java.math.BigDecimal;
import tn.esprit.gbb.loan.entity.LoanProduct;

public record LoanProductResponse(Long id, String code, String name, BigDecimal minAmount,
                                  BigDecimal maxAmount, BigDecimal repaymentRate, boolean active) {
    public static LoanProductResponse from(LoanProduct product) {
        return new LoanProductResponse(product.getId(), product.getCode(), product.getName(),
            product.getMinAmount(), product.getMaxAmount(), product.getRepaymentRate(), product.isActive());
    }
}
