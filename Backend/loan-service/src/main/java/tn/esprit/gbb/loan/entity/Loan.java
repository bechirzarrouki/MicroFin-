package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class Loan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long merchantId;
    @Column(nullable = false)
    private Long walletId;
    @Column(nullable = false)
    private Long productId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal requestedAmount;
    @Column(precision = 19, scale = 2)
    private BigDecimal approvedAmount;
    @Column(precision = 19, scale = 2)
    private BigDecimal fee;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalDue;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amountRepaid;
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal repaymentRate;
    private Integer scoreAtRequest;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;
    @Column(nullable = false)
    private LocalDateTime requestedAt;
    private LocalDateTime disbursedAt;
    private LocalDate dueDate;
    @OneToMany(mappedBy = "loan")
    private java.util.List<Repayment> repayments = new java.util.ArrayList<>();
    @OneToOne(mappedBy = "loan")
    private LoanDecision decision;
    protected Loan() { }

    public Loan(Long merchantId, Long walletId, Long productId, BigDecimal requestedAmount,
                BigDecimal repaymentRate, LocalDate dueDate) {
        this.merchantId = merchantId;
        this.walletId = walletId;
        this.productId = productId;
        this.requestedAmount = requestedAmount;
        this.repaymentRate = repaymentRate;
        this.dueDate = dueDate;
        this.amountRepaid = BigDecimal.ZERO;
        this.status = LoanStatus.PENDING;
        this.requestedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public void revise(Long walletId, Long productId, BigDecimal requestedAmount,
                       BigDecimal repaymentRate, LocalDate dueDate) {
        this.walletId = walletId;
        this.productId = productId;
        this.requestedAmount = requestedAmount;
        this.repaymentRate = repaymentRate;
        this.dueDate = dueDate;
    }

    public void approve(int score) {
        this.scoreAtRequest = score;
        this.approvedAmount = requestedAmount;
        this.fee = BigDecimal.ZERO.setScale(2);
        this.totalDue = approvedAmount.add(fee);
        this.status = LoanStatus.APPROVED;
    }
    public void reject(int score) { this.scoreAtRequest = score; this.status = LoanStatus.REJECTED; }
    public void markDisbursed() {
        this.disbursedAt = LocalDateTime.now(ZoneOffset.UTC);
        this.status = LoanStatus.DISBURSED;
    }
    public void recordRepayment(BigDecimal amount) {
        this.amountRepaid = amountRepaid.add(amount);
        this.status = remainingAmount().signum() == 0 ? LoanStatus.REPAID : LoanStatus.IN_REPAYMENT;
    }
    public BigDecimal remainingAmount() {
        return totalDue == null ? BigDecimal.ZERO : totalDue.subtract(amountRepaid).max(BigDecimal.ZERO);
    }

    public Long getId() { return id; }
    public Long getMerchantId() { return merchantId; }
    public Long getWalletId() { return walletId; }
    public Long getProductId() { return productId; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public BigDecimal getFee() { return fee; }
    public BigDecimal getTotalDue() { return totalDue; }
    public BigDecimal getAmountRepaid() { return amountRepaid; }
    public Integer getScoreAtRequest() { return scoreAtRequest; }
    public LocalDateTime getDisbursedAt() { return disbursedAt; }
    public BigDecimal getRepaymentRate() { return repaymentRate; }
    public LoanStatus getStatus() { return status; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDate getDueDate() { return dueDate; }
}
