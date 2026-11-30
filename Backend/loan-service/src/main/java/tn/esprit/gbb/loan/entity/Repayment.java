package tn.esprit.gbb.loan.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class Repayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String sourceTransactionRef;
    @Column(unique = true)
    private String idempotencyKey;
    @Enumerated(EnumType.STRING)
    private RepaymentStatus status;
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id")
    private Loan loan;
    protected Repayment() { }
    public Repayment(Loan loan, BigDecimal amount, String sourceTransactionRef, String idempotencyKey) {
        this.loan = loan; this.amount = amount; this.sourceTransactionRef = sourceTransactionRef;
        this.idempotencyKey = idempotencyKey; this.status = RepaymentStatus.PENDING;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
    public void done() { this.status = RepaymentStatus.DONE; }
    public void failed() { this.status = RepaymentStatus.FAILED; }
    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public String getSourceTransactionRef() { return sourceTransactionRef; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public RepaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Loan getLoan() { return loan; }
}
