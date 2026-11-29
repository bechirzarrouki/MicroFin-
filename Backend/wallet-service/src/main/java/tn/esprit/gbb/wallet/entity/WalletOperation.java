package tn.esprit.gbb.wallet.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class WalletOperation {
    public enum Type { CREDIT, DEBIT }
    public enum Reason { PAYMENT, LOAN_DISBURSEMENT, LOAN_REPAYMENT, WITHDRAWAL, REFUND }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long walletId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public Type type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) public Reason reason;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal balanceAfter;
    @Column(length = 100) public String referenceId;
    @Column(nullable = false, unique = true, length = 100) public String idempotencyKey;
    @Column(nullable = false) public LocalDateTime createdAt;
    protected WalletOperation() { }
    public WalletOperation(Long walletId, Type type, Reason reason, BigDecimal amount,
                           BigDecimal balanceAfter, String referenceId, String idempotencyKey) {
        this.walletId = walletId; this.type = type; this.reason = reason; this.amount = amount;
        this.balanceAfter = balanceAfter; this.referenceId = referenceId;
        this.idempotencyKey = idempotencyKey; this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
