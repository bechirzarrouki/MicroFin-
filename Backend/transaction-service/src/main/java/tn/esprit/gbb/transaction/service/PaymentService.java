package tn.esprit.gbb.transaction.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.transaction.client.*;
import tn.esprit.gbb.transaction.entity.*;
import tn.esprit.gbb.transaction.repository.*;

@Service
public class PaymentService {
    public record SalesSummary(BigDecimal monthlyRevenue, int transactionCount30d) { }
    private final TransactionRepository transactions;
    private final RefundRepository refunds;
    private final FraudClient fraud;
    private final WalletClient wallet;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    public PaymentService(TransactionRepository transactions, RefundRepository refunds, FraudClient fraud,
                          WalletClient wallet, KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.transactions = transactions; this.refunds = refunds; this.fraud = fraud;
        this.wallet = wallet; this.kafka = kafka; this.json = json;
    }
    public List<Transaction> list(Long merchantId) {
        return merchantId == null ? transactions.findAll() : transactions.findByMerchantIdOrderByCreatedAtDesc(merchantId);
    }
    public Transaction get(String reference) { return transactions.findByReference(reference).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found")); }
    public SalesSummary summary(Long merchantId) {
        BigDecimal net = BigDecimal.ZERO;
        int count = 0;
        LocalDateTime cutoff = LocalDateTime.now(ZoneOffset.UTC).minus(30, ChronoUnit.DAYS);
        for (Transaction tx : transactions.findByMerchantIdOrderByCreatedAtDesc(merchantId)) {
            if (tx.status != Transaction.Status.COMPLETED || tx.completedAt == null
                || tx.completedAt.isBefore(cutoff)) continue;
            BigDecimal refunded = refunds.refundedAmount(tx.id);
            net = net.add(tx.amount).subtract(refunded == null ? BigDecimal.ZERO : refunded);
            count++;
        }
        return new SalesSummary(net.max(BigDecimal.ZERO), count);
    }
    @Transactional public Transaction create(String reference, Long merchantId, Long walletId,
            String customerPhone, BigDecimal amount, Transaction.Channel channel, String nationalId) {
        Transaction existing = transactions.findByReference(reference).orElse(null);
        if (existing != null) {
            if (!existing.merchantId.equals(merchantId) || !existing.walletId.equals(walletId)
                || existing.amount.compareTo(amount) != 0 || existing.channel != channel
                || !Objects.equals(existing.customerPhone, customerPhone))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment reference reused");
            return existing;
        }
        requireWallet(merchantId, walletId);
        Transaction tx = new Transaction(reference, merchantId, walletId, customerPhone, amount, channel);
        try {
            tx.fraudDecision = fraud.check(new FraudClient.CheckRequest(reference, merchantId, amount, nationalId)).decision();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Fraud service unavailable");
        }
        if ("BLOCK".equals(tx.fraudDecision)) {
            tx.status = Transaction.Status.FAILED; tx.failureReason = "Blocked by fraud rules";
        } else if ("REVIEW".equals(tx.fraudDecision)) {
            tx.status = Transaction.Status.PENDING_REVIEW;
        } else {
            credit(tx);
        }
        return transactions.save(tx);
    }
    @Transactional public Transaction approve(String reference) {
        Transaction tx = get(reference);
        if (tx.status != Transaction.Status.PENDING_REVIEW)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment is not pending review");
        credit(tx);
        return tx;
    }
    @Transactional public Transaction retry(String reference) {
        Transaction tx = get(reference);
        if (tx.status != Transaction.Status.FAILED || !"Wallet unavailable".equals(tx.failureReason))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment cannot be retried");
        credit(tx);
        return tx;
    }
    private void credit(Transaction tx) {
        try {
            wallet.credit(tx.walletId, new WalletClient.OperationRequest(tx.amount, "PAYMENT",
                tx.reference, "payment:" + tx.reference));
            tx.status = Transaction.Status.COMPLETED;
            tx.completedAt = LocalDateTime.now(ZoneOffset.UTC);
            tx.failureReason = null;
            publish("TransactionCompleted", tx.merchantId, Map.of("transactionRef", tx.reference,
                "merchantId", tx.merchantId, "walletId", tx.walletId, "amount", tx.amount));
        } catch (FeignException e) {
            tx.status = Transaction.Status.FAILED; tx.failureReason = "Wallet unavailable";
        }
    }
    @Transactional public Refund refund(String reference, BigDecimal amount, String reason, String idempotencyKey) {
        Transaction tx = get(reference);
        if (tx.status != Transaction.Status.COMPLETED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only completed payments can be refunded");
        Refund existing = refunds.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            if (!existing.transactionId.equals(tx.id) || existing.amount.compareTo(amount) != 0)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Refund key reused");
            return existing;
        }
        BigDecimal refunded = refunds.refundedAmount(tx.id);
        if (refunded == null) refunded = BigDecimal.ZERO;
        if (refunded.add(amount).compareTo(tx.amount) > 0)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Refund exceeds payment");
        try {
            wallet.debit(tx.walletId, new WalletClient.OperationRequest(amount, "REFUND", reference,
                "refund:" + idempotencyKey));
        } catch (FeignException e) {
            if (e.status() == 422) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Wallet has insufficient funds for refund");
            if (e.status() == 409) throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet cannot be debited");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Wallet refund failed");
        }
        Refund saved = refunds.save(new Refund(tx.id, amount, reason, idempotencyKey));
        publish("TransactionRefunded", tx.merchantId, Map.of("transactionRef", reference,
            "merchantId", tx.merchantId, "amount", amount));
        return saved;
    }
    public List<Refund> refunds(String reference) {
        return refunds.findByTransactionIdOrderByCreatedAtDesc(get(reference).id);
    }
    private void requireWallet(Long merchantId, Long walletId) {
        try {
            WalletClient.WalletResponse found = wallet.get(walletId);
            if (!merchantId.equals(found.merchantId()) || !"ACTIVE".equals(found.status()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet does not belong to an active merchant");
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Wallet service unavailable");
        }
    }
    private void publish(String type, Long merchantId, Map<String, Object> payload) {
        try {
            String event = json.writeValueAsString(Map.of(
                "eventId", UUID.randomUUID().toString(), "eventType", type, "version", 1,
                "occurredAt", Instant.now().toString(), "producer", "transaction-service",
                "aggregateId", merchantId.toString(), "payload", payload));
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { kafka.send("transaction-events", merchantId.toString(), event); }
                });
            } else kafka.send("transaction-events", merchantId.toString(), event);
        } catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize payment event", e); }
    }
}
