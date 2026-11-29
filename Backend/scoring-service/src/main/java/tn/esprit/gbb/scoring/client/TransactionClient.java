package tn.esprit.gbb.scoring.client;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
@FeignClient(name = "transaction-service")
public interface TransactionClient {
    record SalesSummary(BigDecimal monthlyRevenue, int transactionCount30d) { }
    @GetMapping("/api/transactions/summary") SalesSummary summary(@RequestParam("merchantId") Long merchantId);
}
