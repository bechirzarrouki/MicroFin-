package tn.esprit.gbb.loan.client;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name = "wallet-service")
public interface WalletClient {
    record WalletResponse(Long id, Long merchantId, String status) { }
    record OperationRequest(BigDecimal amount, String reason, String referenceId, String idempotencyKey) { }
    @GetMapping("/api/wallets/{id}") WalletResponse get(@PathVariable("id") Long id);
    @PostMapping("/api/wallets/{id}/credit") Object credit(@PathVariable("id") Long id, @RequestBody OperationRequest request);
    @PostMapping("/api/wallets/{id}/debit") Object debit(@PathVariable("id") Long id, @RequestBody OperationRequest request);
}
