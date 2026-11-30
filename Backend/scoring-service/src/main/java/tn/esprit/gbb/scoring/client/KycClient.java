package tn.esprit.gbb.scoring.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name = "kyc-service")
public interface KycClient {
    record Merchant(Long id, String sector, String status, String createdAt) { }
    @GetMapping("/api/merchants/{id}") Merchant get(@PathVariable("id") Long id);
}
