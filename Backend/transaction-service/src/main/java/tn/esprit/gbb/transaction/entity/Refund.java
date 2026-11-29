package tn.esprit.gbb.transaction.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
@Entity @Table(name = "refunds")
public class Refund {
    public enum Status { REQUESTED, DONE, REJECTED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long transactionId;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Column(nullable = false) public String reason;
    @Column(nullable = false, unique = true, length = 100) public String idempotencyKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public Status status;
    @Column(nullable = false) public LocalDateTime createdAt;
    protected Refund() { }
    public Refund(Long transactionId, BigDecimal amount, String reason, String idempotencyKey) {
        this.transactionId = transactionId; this.amount = amount; this.reason = reason;
        this.idempotencyKey = idempotencyKey; this.status = Status.DONE;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
