package tn.esprit.gbb.loan.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.gbb.loan.dto.LoanRequest;
import tn.esprit.gbb.loan.dto.LoanResponse;
import tn.esprit.gbb.loan.service.LoanApplicationService;
import tn.esprit.gbb.loan.service.LoanLifecycleService;
import tn.esprit.gbb.loan.entity.DecisionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
    private final LoanApplicationService loans;
    private final LoanLifecycleService lifecycle;

    public LoanController(LoanApplicationService loans, LoanLifecycleService lifecycle) {
        this.loans = loans;
        this.lifecycle = lifecycle;
    }
    public record DecisionRequest(@NotBlank String decidedBy, @NotNull DecisionType decision, String comment) { }
    public record RepaymentRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,
                                   String sourceTransactionRef, @NotBlank String idempotencyKey) { }

    @GetMapping
    public List<LoanResponse> list(@RequestParam(required = false) Long merchantId) {
        return loans.list(merchantId);
    }

    @GetMapping("/{id}")
    public LoanResponse get(@PathVariable Long id) { return loans.get(id); }

    @PostMapping
    public ResponseEntity<LoanResponse> create(@Valid @RequestBody LoanRequest request) {
        LoanResponse created = loans.create(request);
        return ResponseEntity.created(URI.create("/api/loans/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public LoanResponse update(@PathVariable Long id, @Valid @RequestBody LoanRequest request) {
        return loans.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        loans.delete(id);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/{id}/decision")
    public LoanLifecycleService.DecisionResponse decision(@PathVariable Long id) {
        return lifecycle.decision(id);
    }
    @PatchMapping("/{id}/decision")
    public LoanResponse decide(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        return lifecycle.decide(id, request.decidedBy(), request.decision(), request.comment());
    }
    @PostMapping("/{id}/auto-decision")
    public LoanResponse autoDecide(@PathVariable Long id) { return lifecycle.autoDecide(id); }
    @PostMapping("/{id}/disburse")
    public LoanResponse disburse(@PathVariable Long id) { return lifecycle.disburse(id); }
    @GetMapping("/{id}/repayments")
    public List<LoanLifecycleService.RepaymentResponse> repayments(@PathVariable Long id) {
        return lifecycle.repayments(id);
    }
    @PostMapping("/{id}/repayments")
    public LoanLifecycleService.RepaymentResponse repay(@PathVariable Long id,
            @Valid @RequestBody RepaymentRequest request) {
        return lifecycle.repay(id, request.amount(), request.sourceTransactionRef(), request.idempotencyKey());
    }
}
