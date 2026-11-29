package tn.esprit.gbb.fraud.entity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("fraud_checks")
public class FraudCheck {
    public enum Decision { ALLOW, REVIEW, BLOCK }
    @Id public String id;
    @Indexed(unique = true) public String transactionRef;
    @Indexed public Long merchantId;
    public BigDecimal amount;
    public Decision decision;
    public int riskScore;
    public List<String> triggeredRules;
    public Instant checkedAt;
    public FraudCheck() { }
    public FraudCheck(String transactionRef, Long merchantId, BigDecimal amount, Decision decision,
                      int riskScore, List<String> triggeredRules) {
        this.transactionRef = transactionRef; this.merchantId = merchantId; this.amount = amount;
        this.decision = decision; this.riskScore = riskScore; this.triggeredRules = triggeredRules;
        this.checkedAt = Instant.now();
    }
}
