package tn.esprit.gbb.transaction.client;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
@FeignClient(name = "fraud-service")
public interface FraudClient {
    record CheckRequest(String transactionRef, Long merchantId, BigDecimal amount, String nationalId) { }
    record CheckResponse(String decision) { }
    @PostMapping("/api/fraud/check") CheckResponse check(@RequestBody CheckRequest request);
}
