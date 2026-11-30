package tn.esprit.gbb.wallet.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gbb.wallet.entity.*;
import tn.esprit.gbb.wallet.service.WalletService;

@RestController @RequestMapping("/api/wallets")
public class WalletController {
    public record CreateRequest(@NotNull @Positive Long merchantId) { }
    public record StatusRequest(@NotNull Wallet.Status status) { }
    public record OperationRequest(@NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull WalletOperation.Reason reason, String referenceId, @NotBlank String idempotencyKey) { }
    private final WalletService service;
    public WalletController(WalletService service) { this.service = service; }
    @GetMapping public List<Wallet> list() { return service.list(); }
    @GetMapping("/{id}") public Wallet get(@PathVariable Long id) { return service.get(id); }
    @GetMapping("/merchant/{merchantId}") public Wallet byMerchant(@PathVariable Long merchantId) {
        return service.byMerchant(merchantId);
    }
    @GetMapping("/{id}/operations") public List<WalletOperation> history(@PathVariable Long id) {
        return service.history(id);
    }
    @PostMapping public ResponseEntity<Wallet> create(@Valid @RequestBody CreateRequest request) {
        Wallet saved = service.create(request.merchantId());
        return ResponseEntity.created(URI.create("/api/wallets/" + saved.id)).body(saved);
    }
    @PatchMapping("/{id}/status") public Wallet status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return service.setStatus(id, request.status());
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/credit") public WalletOperation credit(@PathVariable Long id,
            @Valid @RequestBody OperationRequest request) {
        return service.move(id, WalletOperation.Type.CREDIT, request.reason(), request.amount(),
            request.referenceId(), request.idempotencyKey());
    }
    @PostMapping("/{id}/debit") public WalletOperation debit(@PathVariable Long id,
            @Valid @RequestBody OperationRequest request) {
        return service.move(id, WalletOperation.Type.DEBIT, request.reason(), request.amount(),
            request.referenceId(), request.idempotencyKey());
    }
}
