package tn.esprit.gbb.wallet.service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.wallet.client.KycClient;
import tn.esprit.gbb.wallet.entity.*;
import tn.esprit.gbb.wallet.repository.*;

@Service
public class WalletService {
    private final WalletRepository wallets;
    private final WalletOperationRepository operations;
    private final KycClient kyc;
    public WalletService(WalletRepository wallets, WalletOperationRepository operations, KycClient kyc) {
        this.wallets = wallets; this.operations = operations; this.kyc = kyc;
    }
    public List<Wallet> list() { return wallets.findAll(); }
    public Wallet get(Long id) { return wallets.findById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found")); }
    public Wallet byMerchant(Long merchantId) { return wallets.findByMerchantId(merchantId).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found")); }
    public List<WalletOperation> history(Long id) { get(id); return operations.findByWalletIdOrderByCreatedAtDesc(id); }
    @CircuitBreaker(name = "kyc")
    public void requireVerified(Long merchantId) {
        try {
            if (!"VERIFIED".equals(kyc.status(merchantId).status()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Merchant is not verified");
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "KYC service unavailable");
        }
    }
    @Transactional public Wallet create(Long merchantId) {
        if (wallets.findByMerchantId(merchantId).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Merchant already has a wallet");
        requireVerified(merchantId);
        return wallets.save(new Wallet(merchantId));
    }
    @Transactional public Wallet setStatus(Long id, Wallet.Status status) {
        Wallet wallet = wallets.findLockedById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
        if (wallet.status == Wallet.Status.CLOSED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Closed wallet cannot change");
        if (status == Wallet.Status.CLOSED && wallet.balance.signum() != 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet balance must be zero");
        wallet.status = status;
        return wallet;
    }
    @Transactional public void delete(Long id) {
        Wallet wallet = get(id);
        if (wallet.balance.signum() != 0 || operations.existsByWalletId(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet has funds or history");
        wallets.delete(wallet);
    }
    @Transactional public WalletOperation move(Long id, WalletOperation.Type type,
            WalletOperation.Reason reason, BigDecimal amount, String referenceId, String idempotencyKey) {
        Wallet wallet = wallets.findLockedById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
        WalletOperation previous = operations.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (previous != null) {
            if (!previous.walletId.equals(id) || previous.type != type || previous.reason != reason
                || previous.amount.compareTo(amount) != 0 || !Objects.equals(previous.referenceId, referenceId))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key reused with different operation");
            return previous;
        }
        if (wallet.status != Wallet.Status.ACTIVE)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet is not active");
        BigDecimal next = type == WalletOperation.Type.CREDIT
            ? wallet.balance.add(amount) : wallet.balance.subtract(amount);
        if (next.signum() < 0) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds");
        wallet.balance = next;
        return operations.save(new WalletOperation(id, type, reason, amount, next, referenceId, idempotencyKey));
    }
}
