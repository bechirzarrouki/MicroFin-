package tn.esprit.gbb.kyc.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class KycReview {
    public enum Decision { APPROVED, REJECTED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long merchantId;
    @Column(nullable = false, length = 100) public String reviewerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public Decision decision;
    @Column(length = 500) public String comment;
    @Column(nullable = false) public LocalDateTime reviewedAt;
    protected KycReview() { }
    public KycReview(Long merchantId, String reviewerId, Decision decision, String comment) {
        this.merchantId = merchantId; this.reviewerId = reviewerId.trim(); this.decision = decision;
        this.comment = comment; this.reviewedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
