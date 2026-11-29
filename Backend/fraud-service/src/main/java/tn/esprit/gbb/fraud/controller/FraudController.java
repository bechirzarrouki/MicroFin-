package tn.esprit.gbb.fraud.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.fraud.entity.*;
import tn.esprit.gbb.fraud.repository.*;

@RestController @RequestMapping("/api/fraud")
public class FraudController {
    public record CheckRequest(@NotBlank String transactionRef, @NotNull @Positive Long merchantId,
        @NotNull @DecimalMin("0.01") BigDecimal amount, String nationalId) { }
    public record BlacklistRequest(@NotBlank String nationalId, @NotBlank String reason,
        @NotBlank String addedBy) { }
    public record AlertRequest(@NotNull FraudAlert.Status status) { }
    private final BlacklistRepository blacklist;
    private final FraudCheckRepository checks;
    private final FraudAlertRepository alerts;
    private final RiskProfileRepository profiles;
    public FraudController(BlacklistRepository blacklist, FraudCheckRepository checks,
                           FraudAlertRepository alerts, RiskProfileRepository profiles) {
        this.blacklist = blacklist; this.checks = checks; this.alerts = alerts; this.profiles = profiles;
    }
    @PostMapping("/check") public FraudCheck check(@Valid @RequestBody CheckRequest request) {
        FraudCheck previous = checks.findByTransactionRef(request.transactionRef()).orElse(null);
        if (previous != null) {
            if (!previous.merchantId.equals(request.merchantId()) || previous.amount.compareTo(request.amount()) != 0)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction reference reused");
            return previous;
        }
        List<String> rules = new ArrayList<>();
        boolean blocked = request.nationalId() != null && blacklist.findByNationalId(
            request.nationalId().trim().toUpperCase(Locale.ROOT)).isPresent();
        if (blocked) rules.add("BLACKLIST");
        if (request.amount().compareTo(new BigDecimal("5000.00")) > 0) rules.add("UNUSUAL_AMOUNT");
        long recent = checks.countByMerchantIdAndCheckedAtAfter(request.merchantId(),
            Instant.now().minus(10, ChronoUnit.MINUTES));
        if (recent >= 5) rules.add("VELOCITY");
        FraudCheck.Decision decision = blocked ? FraudCheck.Decision.BLOCK
            : rules.isEmpty() ? FraudCheck.Decision.ALLOW : FraudCheck.Decision.REVIEW;
        int score = blocked ? 100 : Math.min(90, rules.size() * 55);
        FraudCheck saved = checks.save(new FraudCheck(request.transactionRef(), request.merchantId(),
            request.amount(), decision, score, rules));
        RiskProfile profile = profiles.findByMerchantId(request.merchantId()).orElseGet(
            () -> new RiskProfile(request.merchantId()));
        profile.riskScore = score; profile.recentTransactions = (int) recent + 1;
        profile.avgTransactionAmount = profile.avgTransactionAmount.multiply(BigDecimal.valueOf(recent))
            .add(request.amount()).divide(BigDecimal.valueOf(recent + 1), 2, java.math.RoundingMode.HALF_UP);
        profile.lastUpdated = Instant.now(); profiles.save(profile);
        for (String rule : rules) {
            FraudAlert.Type type = FraudAlert.Type.valueOf(rule);
            alerts.save(new FraudAlert(request.merchantId(), type,
                blocked ? FraudAlert.Severity.CRITICAL : FraudAlert.Severity.MEDIUM,
                rule + " on transaction " + request.transactionRef()));
        }
        return saved;
    }
    @GetMapping("/checks") public List<FraudCheck> checks(@RequestParam(required = false) Long merchantId) {
        return merchantId == null ? checks.findAll() : checks.findByMerchantIdOrderByCheckedAtDesc(merchantId);
    }
    @GetMapping("/checks/{id}") public FraudCheck checkById(@PathVariable String id) { return checks.findById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
    @GetMapping("/blacklist") public List<BlacklistEntry> blacklist() { return blacklist.findAll(); }
    @GetMapping("/blacklist/check") public boolean blacklisted(@RequestParam String nationalId) {
        return blacklist.findByNationalId(nationalId.trim().toUpperCase(Locale.ROOT)).isPresent();
    }
    @PostMapping("/blacklist") public ResponseEntity<BlacklistEntry> addBlacklist(
            @Valid @RequestBody BlacklistRequest request) {
        String nationalId = request.nationalId().trim().toUpperCase(Locale.ROOT);
        if (blacklist.findByNationalId(nationalId).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already blacklisted");
        BlacklistEntry saved = blacklist.save(new BlacklistEntry(nationalId, request.reason(), request.addedBy()));
        return ResponseEntity.created(URI.create("/api/fraud/blacklist/" + saved.id)).body(saved);
    }
    @DeleteMapping("/blacklist/{id}") public ResponseEntity<Void> removeBlacklist(@PathVariable String id) {
        if (!blacklist.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        blacklist.deleteById(id); return ResponseEntity.noContent().build();
    }
    @GetMapping("/alerts") public List<FraudAlert> alerts(@RequestParam(required = false) Long merchantId) {
        return merchantId == null ? alerts.findAll() : alerts.findByMerchantIdOrderByCreatedAtDesc(merchantId);
    }
    @GetMapping("/alerts/{id}") public FraudAlert alert(@PathVariable String id) { return alerts.findById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
    @PatchMapping("/alerts/{id}") public FraudAlert updateAlert(@PathVariable String id,
            @Valid @RequestBody AlertRequest request) {
        FraudAlert alert = alert(id); alert.status = request.status();
        alert.resolvedAt = request.status() == FraudAlert.Status.OPEN ? null : Instant.now();
        return alerts.save(alert);
    }
    @GetMapping("/profiles") public List<RiskProfile> profiles() { return profiles.findAll(); }
    @GetMapping("/profiles/{merchantId}") public RiskProfile profile(@PathVariable Long merchantId) {
        return profiles.findByMerchantId(merchantId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
