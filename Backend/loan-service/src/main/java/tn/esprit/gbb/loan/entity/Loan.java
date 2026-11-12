package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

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
        this.requestedAt = LocalDateTime.now();
    }

    public void revise(Long walletId, Long productId, BigDecimal requestedAmount,
                       BigDecimal repaymentRate, LocalDate dueDate) {
        this.walletId = walletId;
        this.productId = productId;
        this.requestedAmount = requestedAmount;
        this.repaymentRate = repaymentRate;
        this.dueDate = dueDate;
    }

    public Long getId() { return id; }
    public Long getMerchantId() { return merchantId; }
    public Long getWalletId() { return walletId; }
    public Long getProductId() { return productId; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public BigDecimal getRepaymentRate() { return repaymentRate; }
    public LoanStatus getStatus() { return status; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDate getDueDate() { return dueDate; }
}
