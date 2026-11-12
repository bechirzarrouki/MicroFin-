package tn.esprit.gbb.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.esprit.gbb.loan.entity.Loan;
import tn.esprit.gbb.loan.entity.LoanStatus;

public record LoanResponse(Long id, Long merchantId, Long walletId, Long productId,
                           BigDecimal requestedAmount, BigDecimal repaymentRate, LoanStatus status,
                           LocalDateTime requestedAt, LocalDate dueDate) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(loan.getId(), loan.getMerchantId(), loan.getWalletId(),
            loan.getProductId(), loan.getRequestedAmount(), loan.getRepaymentRate(),
            loan.getStatus(), loan.getRequestedAt(), loan.getDueDate());
    }
}
