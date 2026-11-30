package tn.esprit.gbb.fraud.entity;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("risk_profiles")
public class RiskProfile {
    @Id public String id;
    @Indexed(unique = true) public Long merchantId;
    public int riskScore;
    public BigDecimal avgTransactionAmount;
    public int recentTransactions;
    public Instant lastUpdated;
    public RiskProfile() { }
    public RiskProfile(Long merchantId) {
        this.merchantId = merchantId; this.avgTransactionAmount = BigDecimal.ZERO;
        this.lastUpdated = Instant.now();
    }
}
