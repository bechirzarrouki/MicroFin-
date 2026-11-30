package tn.esprit.gbb.scoring.entity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("credit_scores")
public class CreditScore {
    public enum RiskLevel { LOW, MEDIUM, HIGH, VERY_HIGH }
    public record Features(BigDecimal monthlyRevenue, int transactionCount30d,
                           BigDecimal averageTicket, int activeDays30d, int loansRepaid,
                           int lateRepayments) { }
    public record Snapshot(int score, RiskLevel riskLevel, Instant computedAt) { }
    @Id public String id;
    @Indexed(unique = true) public Long merchantId;
    public int score;
    public RiskLevel riskLevel;
    public BigDecimal maxEligibleAmount;
    public boolean partial;
    public Instant computedAt;
    public Features features;
    public List<Snapshot> history = new ArrayList<>();
    public List<String> processedEventIds = new ArrayList<>();
    public CreditScore() { }
    public CreditScore(Long merchantId) { this.merchantId = merchantId; }
}
