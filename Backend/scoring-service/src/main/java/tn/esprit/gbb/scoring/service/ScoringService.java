package tn.esprit.gbb.scoring.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.scoring.client.*;
import tn.esprit.gbb.scoring.entity.CreditScore;
import tn.esprit.gbb.scoring.repository.CreditScoreRepository;

@Service
public class ScoringService {
    private final CreditScoreRepository scores;
    private final KycClient kyc;
    private final TransactionClient transactions;
    private final ObjectMapper json;
    public ScoringService(CreditScoreRepository scores, KycClient kyc,
                          TransactionClient transactions, ObjectMapper json) {
        this.scores = scores; this.kyc = kyc; this.transactions = transactions; this.json = json;
    }
    public List<CreditScore> list() { return scores.findAll(); }
    public CreditScore get(Long merchantId) { return scores.findByMerchantId(merchantId).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit score not found")); }
    public void delete(Long merchantId) { scores.delete(get(merchantId)); }
    public CreditScore recompute(Long merchantId) {
        CreditScore score = scores.findByMerchantId(merchantId).orElseGet(() -> new CreditScore(merchantId));
        boolean partial = false;
        try {
            if (!"VERIFIED".equals(kyc.get(merchantId).status()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Merchant is not verified");
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant not found");
        } catch (FeignException e) { partial = true; }
        BigDecimal revenue = BigDecimal.ZERO;
        int count = 0;
        try {
            TransactionClient.SalesSummary summary = transactions.summary(merchantId);
            revenue = summary.monthlyRevenue(); count = summary.transactionCount30d();
        } catch (FeignException e) {
            partial = true;
            if (score.features != null) {
                revenue = score.features.monthlyRevenue(); count = score.features.transactionCount30d();
            }
        }
        compute(score, revenue, count, partial);
        return scores.save(score);
    }
    @KafkaListener(topics = "transaction-events", groupId = "scoring-service")
    public void onTransaction(String message) throws Exception {
        JsonNode event = json.readTree(message);
        String type = event.path("eventType").asText();
        if (!"TransactionCompleted".equals(type) && !"TransactionRefunded".equals(type)) return;
        JsonNode payload = event.path("payload");
        long merchantId = payload.path("merchantId").asLong();
        CreditScore score = scores.findByMerchantId(merchantId).orElseGet(() -> new CreditScore(merchantId));
        String eventId = event.path("eventId").asText();
        if (score.processedEventIds.contains(eventId)) return;
        score = recompute(merchantId);
        score.processedEventIds.add(eventId);
        scores.save(score);
    }
    private static void compute(CreditScore score, BigDecimal revenue, int count, boolean partial) {
        int value = Math.min(1000, 400 + count * 25 + revenue.divide(new BigDecimal("100"), 0,
            RoundingMode.DOWN).intValue());
        score.score = value;
        score.riskLevel = value >= 750 ? CreditScore.RiskLevel.LOW
            : value >= 600 ? CreditScore.RiskLevel.MEDIUM
            : value >= 450 ? CreditScore.RiskLevel.HIGH : CreditScore.RiskLevel.VERY_HIGH;
        score.maxEligibleAmount = revenue.multiply(new BigDecimal("1.5")).setScale(2, RoundingMode.HALF_UP);
        score.partial = partial; score.computedAt = Instant.now();
        BigDecimal average = count == 0 ? BigDecimal.ZERO : revenue.divide(BigDecimal.valueOf(count), 2,
            RoundingMode.HALF_UP);
        score.features = new CreditScore.Features(revenue, count, average, Math.min(count, 30),
            score.features == null ? 0 : score.features.loansRepaid(),
            score.features == null ? 0 : score.features.lateRepayments());
        score.history.add(new CreditScore.Snapshot(value, score.riskLevel, score.computedAt));
        if (score.history.size() > 100) score.history.remove(0);
    }
}
