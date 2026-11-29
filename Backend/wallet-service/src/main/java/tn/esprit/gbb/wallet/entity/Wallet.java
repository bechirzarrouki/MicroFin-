package tn.esprit.gbb.wallet.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
public class Wallet {
    public enum Status { ACTIVE, FROZEN, CLOSED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public Long merchantId;
    @Column(nullable = false, unique = true, length = 40) public String walletNumber;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal balance;
    @Column(nullable = false, length = 3) public String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public Status status;
    @Version @Column(nullable = false) public Long version;
    @Column(nullable = false) public LocalDateTime createdAt;
    protected Wallet() { }
    public Wallet(Long merchantId) {
        this.merchantId = merchantId;
        this.walletNumber = "MF-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        this.balance = BigDecimal.ZERO.setScale(2);
        this.currency = "TND";
        this.status = Status.ACTIVE;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
