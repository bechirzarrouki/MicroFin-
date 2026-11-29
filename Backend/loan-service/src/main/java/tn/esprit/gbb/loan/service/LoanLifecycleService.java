package tn.esprit.gbb.loan.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.loan.client.*;
import tn.esprit.gbb.loan.dto.LoanResponse;
import tn.esprit.gbb.loan.entity.*;
import tn.esprit.gbb.loan.repository.*;

@Service
public class LoanLifecycleService {
    public record DecisionResponse(Long id, String decidedBy, DecisionType decision,
                                   String comment, java.time.LocalDateTime decidedAt) {
        public static DecisionResponse from(LoanDecision value) {
            return new DecisionResponse(value.getId(), value.getDecidedBy(), value.getDecision(),
                value.getComment(), value.getDecidedAt());
        }
    }
    public record RepaymentResponse(Long id, BigDecimal amount, String sourceTransactionRef,
        String idempotencyKey, RepaymentStatus status, java.time.LocalDateTime createdAt) {
        public static RepaymentResponse from(Repayment value) {
            return new RepaymentResponse(value.getId(), value.getAmount(), value.getSourceTransactionRef(),
                value.getIdempotencyKey(), value.getStatus(), value.getCreatedAt());
        }
    }
    private final LoanRepository loans;
    private final LoanDecisionRepository decisions;
    private final RepaymentRepository repayments;
    private final ScoringClient scoring;
    private final WalletClient wallet;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    public LoanLifecycleService(LoanRepository loans, LoanDecisionRepository decisions,
            RepaymentRepository repayments, ScoringClient scoring, WalletClient wallet,
            KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.loans = loans; this.decisions = decisions; this.repayments = repayments;
        this.scoring = scoring; this.wallet = wallet; this.kafka = kafka; this.json = json;
    }
    public DecisionResponse decision(Long loanId) {
        return decisions.findByLoanId(loanId).map(DecisionResponse::from).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Decision not found"));
    }
    @Transactional public LoanResponse decide(Long id, String decidedBy, DecisionType type, String comment) {
        Loan loan = locked(id);
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loan already decided");
        int score = 0;
        if (type == DecisionType.MANUAL_APPROVED || type == DecisionType.AUTO_APPROVED) {
            ScoringClient.ScoreResponse current;
            try { current = scoring.get(loan.getMerchantId()); }
            catch (FeignException.NotFound e) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Score not ready"); }
            catch (FeignException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Scoring unavailable"); }
            if (current.partial() || current.maxEligibleAmount().compareTo(loan.getRequestedAmount()) < 0)
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Loan exceeds verified credit eligibility");
            score = current.score();
            loan.approve(score);
            publish("LoanApproved", loan.getMerchantId(), Map.of("loanId", id,
                "merchantId", loan.getMerchantId(), "amount", loan.getApprovedAmount()));
        } else { loan.reject(score); }
        decisions.save(new LoanDecision(loan, decidedBy, type, comment));
        if (loan.getStatus() == LoanStatus.APPROVED) disburseLocked(loan);
        return LoanResponse.from(loan);
    }
    @Transactional public LoanResponse autoDecide(Long id) {
        Loan loan = locked(id);
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loan already decided");
        ScoringClient.ScoreResponse current;
        try { current = scoring.get(loan.getMerchantId()); }
        catch (FeignException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Score unavailable"); }
        DecisionType type = !current.partial() && current.score() >= 600
            && current.maxEligibleAmount().compareTo(loan.getRequestedAmount()) >= 0
            ? DecisionType.AUTO_APPROVED : DecisionType.AUTO_REJECTED;
        if (type == DecisionType.AUTO_APPROVED) {
            loan.approve(current.score());
            publish("LoanApproved", loan.getMerchantId(), Map.of("loanId", id,
                "merchantId", loan.getMerchantId(), "amount", loan.getApprovedAmount()));
        } else loan.reject(current.score());
        decisions.save(new LoanDecision(loan, "system", type, "Automatic score decision"));
        if (loan.getStatus() == LoanStatus.APPROVED) disburseLocked(loan);
        return LoanResponse.from(loan);
    }
    @Transactional public LoanResponse disburse(Long id) {
        Loan loan = locked(id);
        if (loan.getStatus() != LoanStatus.APPROVED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loan is not approved for disbursement");
        disburseLocked(loan);
        return LoanResponse.from(loan);
    }
    private void disburseLocked(Loan loan) {
        try {
            wallet.credit(loan.getWalletId(), new WalletClient.OperationRequest(loan.getApprovedAmount(),
                "LOAN_DISBURSEMENT", "loan:" + loan.getId(), "loan-disbursement:" + loan.getId()));
            loan.markDisbursed();
            publish("LoanDisbursed", loan.getMerchantId(), Map.of("loanId", loan.getId(),
                "merchantId", loan.getMerchantId(), "amount", loan.getApprovedAmount()));
        } catch (FeignException e) {
            // Keep APPROVED so the idempotent disbursement endpoint can retry safely.
        }
    }
    public List<RepaymentResponse> repayments(Long id) {
        if (!loans.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found");
        return repayments.findByLoanIdOrderByCreatedAtDesc(id).stream().map(RepaymentResponse::from).toList();
    }
    @Transactional public RepaymentResponse repay(Long id, BigDecimal requested, String sourceTransactionRef,
            String idempotencyKey) {
        Loan loan = locked(id);
        String key = "loan:" + id + ":" + idempotencyKey;
        Repayment previous = repayments.findByIdempotencyKey(key).orElse(null);
        if (previous != null) {
            if (previous.getAmount().compareTo(requested) != 0)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Repayment key reused");
            if (previous.getStatus() == RepaymentStatus.FAILED) return apply(previous, loan);
            return RepaymentResponse.from(previous);
        }
        if (!EnumSet.of(LoanStatus.DISBURSED, LoanStatus.IN_REPAYMENT, LoanStatus.LATE).contains(loan.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Loan is not in repayment");
        BigDecimal amount = requested.min(loan.remainingAmount());
        Repayment saved = repayments.save(new Repayment(loan, amount, sourceTransactionRef, key));
        return apply(saved, loan);
    }
    private RepaymentResponse apply(Repayment repayment, Loan loan) {
        try {
            wallet.debit(loan.getWalletId(), new WalletClient.OperationRequest(repayment.getAmount(),
                "LOAN_REPAYMENT", repayment.getSourceTransactionRef(), repayment.getIdempotencyKey()));
            repayment.done(); loan.recordRepayment(repayment.getAmount());
            publish("RepaymentRecorded", loan.getMerchantId(), Map.of("loanId", loan.getId(),
                "merchantId", loan.getMerchantId(), "amount", repayment.getAmount()));
            if (loan.getStatus() == LoanStatus.REPAID)
                publish("LoanRepaid", loan.getMerchantId(), Map.of("loanId", loan.getId(),
                    "merchantId", loan.getMerchantId()));
        } catch (FeignException e) { repayment.failed(); }
        return RepaymentResponse.from(repayment);
    }
    @KafkaListener(topics = "transaction-events", groupId = "loan-service")
    @Transactional public void onTransaction(String message) throws Exception {
        JsonNode event = json.readTree(message);
        if (!"TransactionCompleted".equals(event.path("eventType").asText())) return;
        JsonNode payload = event.path("payload");
        long merchantId = payload.path("merchantId").asLong();
        List<Loan> active = loans.findByMerchantIdAndStatusInOrderByRequestedAtAsc(merchantId,
            EnumSet.of(LoanStatus.DISBURSED, LoanStatus.IN_REPAYMENT, LoanStatus.LATE));
        if (active.isEmpty()) return;
        Loan loan = active.get(0);
        BigDecimal amount = payload.path("amount").decimalValue().multiply(loan.getRepaymentRate())
            .setScale(2, RoundingMode.HALF_UP).min(loan.remainingAmount());
        if (amount.signum() <= 0) return;
        String reference = payload.path("transactionRef").asText();
        repay(loan.getId(), amount, reference, "tx:" + reference);
    }
    private Loan locked(Long id) { return loans.findLockedById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found")); }
    private void publish(String type, Long merchantId, Map<String, Object> payload) {
        try {
            String event = json.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(), "eventType", type, "version", 1,
                "occurredAt", Instant.now().toString(), "producer", "loan-service",
                "aggregateId", merchantId.toString(), "payload", payload));
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { kafka.send("loan-events", merchantId.toString(), event); }
                });
            } else kafka.send("loan-events", merchantId.toString(), event);
        } catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize loan event", e); }
    }
}
