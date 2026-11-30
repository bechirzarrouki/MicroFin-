package tn.esprit.gbb.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.esprit.gbb.loan.entity.Loan;
import tn.esprit.gbb.loan.entity.LoanStatus;

public record LoanResponse(Long id, Long merchantId, Long walletId, Long productId,
                           BigDecimal requestedAmount, BigDecimal approvedAmount, BigDecimal fee,
                           BigDecimal totalDue, BigDecimal amountRepaid, BigDecimal remainingAmount,
                           BigDecimal repaymentRate, Integer scoreAtRequest, LoanStatus status,
                           LocalDateTime requestedAt, LocalDateTime disbursedAt, LocalDate dueDate) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(loan.getId(), loan.getMerchantId(), loan.getWalletId(),
            loan.getProductId(), loan.getRequestedAmount(), loan.getApprovedAmount(), loan.getFee(),
            loan.getTotalDue(), loan.getAmountRepaid(), loan.remainingAmount(), loan.getRepaymentRate(),
            loan.getScoreAtRequest(), loan.getStatus(), loan.getRequestedAt(), loan.getDisbursedAt(),
            loan.getDueDate());
    }
}
