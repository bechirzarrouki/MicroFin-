package tn.esprit.gbb.wallet.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name = "kyc-service")
public interface KycClient {
    record StatusResponse(Long merchantId, String status) { }
    @GetMapping("/api/merchants/{id}/status") StatusResponse status(@PathVariable("id") Long id);
}
