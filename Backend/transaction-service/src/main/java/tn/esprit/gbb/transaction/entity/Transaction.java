package tn.esprit.gbb.transaction.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
@Entity @Table(name = "transactions")
public class Transaction {
    public enum Channel { QR_CODE, CARD, MOBILE }
    public enum Status { INITIATED, PENDING_REVIEW, COMPLETED, FAILED, CANCELLED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true, length = 100) public String reference;
    @Column(nullable = false) public Long merchantId;
    @Column(nullable = false) public Long walletId;
    @Column(length = 40) public String customerPhone;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Column(nullable = false, length = 3) public String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public Channel channel;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public Status status;
    @Column(length = 16) public String fraudDecision;
    public String failureReason;
    @Column(nullable = false) public LocalDateTime createdAt;
    public LocalDateTime completedAt;
    protected Transaction() { }
    public Transaction(String reference, Long merchantId, Long walletId, String customerPhone,
                       BigDecimal amount, Channel channel) {
        this.reference = reference; this.merchantId = merchantId; this.walletId = walletId;
        this.customerPhone = customerPhone; this.amount = amount; this.currency = "TND";
        this.channel = channel; this.status = Status.INITIATED;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
