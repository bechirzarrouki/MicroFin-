package tn.esprit.gbb.kyc.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class KycDocument {
    public enum Type { NATIONAL_ID, TRADE_REGISTER, BUSINESS_LICENSE, PROOF_OF_ADDRESS }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long merchantId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) public Type type;
    @Column(nullable = false) public String fileName;
    @Column(nullable = false, length = 500) public String storagePath;
    @Column(nullable = false) public LocalDateTime uploadedAt;
    protected KycDocument() { }
    public KycDocument(Long merchantId, Type type, String fileName, String storagePath) {
        this.merchantId = merchantId; this.type = type; this.fileName = fileName.trim();
        this.storagePath = storagePath.trim(); this.uploadedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
