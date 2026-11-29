package tn.esprit.gbb.fraud.entity;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("fraud_alerts")
public class FraudAlert {
    public enum Type { VELOCITY, UNUSUAL_AMOUNT, BLACKLIST }
    public enum Severity { LOW, MEDIUM, CRITICAL }
    public enum Status { OPEN, CONFIRMED, DISMISSED }
    @Id public String id;
    @Indexed public Long merchantId;
    public Type type;
    public Severity severity;
    public String description;
    public Status status;
    public Instant createdAt;
    public Instant resolvedAt;
    public FraudAlert() { }
    public FraudAlert(Long merchantId, Type type, Severity severity, String description) {
        this.merchantId = merchantId; this.type = type; this.severity = severity;
        this.description = description; this.status = Status.OPEN; this.createdAt = Instant.now();
    }
}
