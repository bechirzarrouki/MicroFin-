package tn.esprit.gbb.loan.client;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name = "scoring-service")
public interface ScoringClient {
    record ScoreResponse(int score, BigDecimal maxEligibleAmount, boolean partial) { }
    @GetMapping("/api/scores/{merchantId}") ScoreResponse get(@PathVariable("merchantId") Long merchantId);
}
