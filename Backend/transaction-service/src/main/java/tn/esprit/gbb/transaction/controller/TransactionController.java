package tn.esprit.gbb.transaction.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import tn.esprit.gbb.transaction.entity.*;
import tn.esprit.gbb.transaction.service.PaymentService;

@RestController @RequestMapping("/api/transactions")
public class TransactionController {
    public record PaymentRequest(@NotBlank String reference, @NotNull @Positive Long merchantId,
        @NotNull @Positive Long walletId, String customerPhone,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull Transaction.Channel channel, String nationalId) { }
    public record RefundRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String reason, @NotBlank String idempotencyKey) { }
    private final PaymentService service;
    public TransactionController(PaymentService service) { this.service = service; }
    @GetMapping public List<Transaction> list(@RequestParam(required = false) Long merchantId) {
        return service.list(merchantId);
    }
    @GetMapping("/summary") public PaymentService.SalesSummary summary(@RequestParam Long merchantId) {
        return service.summary(merchantId);
    }
    @GetMapping("/{reference}") public Transaction get(@PathVariable String reference) { return service.get(reference); }
    @PostMapping public ResponseEntity<Transaction> create(@Valid @RequestBody PaymentRequest request) {
        Transaction tx = service.create(request.reference(), request.merchantId(), request.walletId(),
            request.customerPhone(), request.amount(), request.channel(), request.nationalId());
        HttpStatus status = tx.status == Transaction.Status.PENDING_REVIEW ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).location(URI.create("/api/transactions/" + tx.reference)).body(tx);
    }
    @PostMapping("/{reference}/approve") public Transaction approve(@PathVariable String reference) {
        return service.approve(reference);
    }
    @PostMapping("/{reference}/retry") public Transaction retry(@PathVariable String reference) {
        return service.retry(reference);
    }
    @GetMapping("/{reference}/refunds") public List<Refund> refunds(@PathVariable String reference) {
        return service.refunds(reference);
    }
    @PostMapping("/{reference}/refunds") public ResponseEntity<Refund> refund(@PathVariable String reference,
            @Valid @RequestBody RefundRequest request) {
        Refund saved = service.refund(reference, request.amount(), request.reason(), request.idempotencyKey());
        return ResponseEntity.created(URI.create("/api/transactions/" + reference + "/refunds/" + saved.id)).body(saved);
    }
}
