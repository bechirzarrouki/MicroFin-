package tn.esprit.gbb.kyc.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import java.nio.charset.StandardCharsets;
import tn.esprit.gbb.kyc.entity.*;
import tn.esprit.gbb.kyc.repository.*;
import tn.esprit.gbb.kyc.service.DocumentStorageService;

@RestController
@RequestMapping("/api/merchants")
public class MerchantController {
    public record MerchantRequest(@NotBlank String firstName, @NotBlank String lastName,
        @NotBlank String nationalId, @NotBlank @Email String email, @NotBlank String phone,
        @NotBlank String businessName, @NotNull Merchant.Sector sector, @NotBlank String address,
        String keycloakUserId) { }
    public record DocumentRequest(@NotNull KycDocument.Type type, @NotBlank String fileName,
                                  @NotBlank String storagePath) { }
    public record ReviewRequest(@NotBlank String reviewerId, @NotNull KycReview.Decision decision,
                                String comment) { }
    public record StatusResponse(Long merchantId, Merchant.Status status) { }
    public record ContactResponse(Long merchantId, String email, String phone) { }

    private final MerchantRepository merchants;
    private final KycDocumentRepository documents;
    private final KycReviewRepository reviews;
    private final DocumentStorageService storage;
    public MerchantController(MerchantRepository merchants, KycDocumentRepository documents,
                              KycReviewRepository reviews, DocumentStorageService storage) {
        this.merchants = merchants; this.documents = documents; this.reviews = reviews;
        this.storage = storage;
    }
    @GetMapping public List<Merchant> list() { return merchants.findAll(); }
    @GetMapping("/user/{userId}") public Merchant byUser(@PathVariable String userId) {
        return merchants.findByKeycloakUserId(userId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant account is not linked"));
    }
    @GetMapping("/{id}") public Merchant get(@PathVariable Long id) { return require(id); }
    @GetMapping("/{id}/status") public StatusResponse status(@PathVariable Long id) {
        return new StatusResponse(id, require(id).status);
    }
    @GetMapping("/{id}/contact") public ContactResponse contact(@PathVariable Long id) {
        Merchant merchant = require(id);
        return new ContactResponse(id, merchant.email, merchant.phone);
    }
    @PostMapping @Transactional public ResponseEntity<Merchant> create(@Valid @RequestBody MerchantRequest request) {
        checkUnique(request, null);
        Merchant saved = merchants.save(new Merchant(request.firstName(), request.lastName(),
            request.nationalId(), request.email(), request.phone(), request.businessName(),
            request.sector(), request.address(), request.keycloakUserId()));
        return ResponseEntity.created(URI.create("/api/merchants/" + saved.id)).body(saved);
    }
    @PutMapping("/{id}") @Transactional public Merchant update(@PathVariable Long id,
            @Valid @RequestBody MerchantRequest request) {
        Merchant merchant = require(id);
        if (merchant.status != Merchant.Status.PENDING_VERIFICATION && merchant.status != Merchant.Status.REJECTED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Verified merchant cannot be edited");
        checkUnique(request, id);
        merchant.update(request.firstName(), request.lastName(), request.nationalId(), request.email(),
            request.phone(), request.businessName(), request.sector(), request.address());
        merchant.status = Merchant.Status.PENDING_VERIFICATION;
        return merchant;
    }
    @DeleteMapping("/{id}") @Transactional public ResponseEntity<Void> delete(@PathVariable Long id) {
        Merchant merchant = require(id);
        if (merchant.status == Merchant.Status.VERIFIED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Verified merchant cannot be deleted");
        documents.findByMerchantIdOrderByUploadedAtDesc(id).forEach(storage::remove);
        documents.deleteByMerchantId(id); reviews.deleteByMerchantId(id); merchants.delete(merchant);
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/documents") @Transactional public ResponseEntity<KycDocument> addDocument(
            @PathVariable Long id, @Valid @RequestBody DocumentRequest request) {
        require(id);
        KycDocument saved = documents.save(new KycDocument(id, request.type(), request.fileName(), request.storagePath()));
        return ResponseEntity.created(URI.create("/api/merchants/" + id + "/documents/" + saved.id)).body(saved);
    }
    @GetMapping("/{id}/documents") public List<KycDocument> listDocuments(@PathVariable Long id) {
        require(id); return documents.findByMerchantIdOrderByUploadedAtDesc(id);
    }
    @PostMapping(value = "/{id}/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional public ResponseEntity<KycDocument> uploadDocument(@PathVariable Long id,
            @RequestParam KycDocument.Type type, @RequestPart("file") MultipartFile file) {
        require(id);
        String path = storage.store(file);
        KycDocument saved = documents.save(new KycDocument(id, type,
            DocumentStorageService.safeName(file.getOriginalFilename()), path));
        return ResponseEntity.created(URI.create("/api/merchants/" + id + "/documents/" + saved.id)).body(saved);
    }
    @GetMapping("/{id}/documents/{documentId}/download") public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id, @PathVariable Long documentId) {
        require(id);
        KycDocument document = documents.findById(documentId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!document.merchantId.equals(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(document.fileName, StandardCharsets.UTF_8).build().toString())
            .contentType(MediaType.APPLICATION_OCTET_STREAM).body(storage.read(document));
    }
    @DeleteMapping("/{id}/documents/{documentId}") @Transactional public ResponseEntity<Void> deleteDocument(
            @PathVariable Long id, @PathVariable Long documentId) {
        if (require(id).status == Merchant.Status.VERIFIED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Verified merchant documents cannot be deleted");
        KycDocument document = documents.findById(documentId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!document.merchantId.equals(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        documents.delete(document); storage.remove(document); return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{id}/review") @Transactional public Merchant review(@PathVariable Long id,
            @Valid @RequestBody ReviewRequest request) {
        Merchant merchant = require(id);
        if (merchant.status != Merchant.Status.PENDING_VERIFICATION)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Merchant is not pending verification");
        if (request.decision() == KycReview.Decision.APPROVED) {
            List<KycDocument> files = documents.findByMerchantIdOrderByUploadedAtDesc(id);
            if (files.stream().noneMatch(file -> file.type == KycDocument.Type.NATIONAL_ID)
                || files.stream().noneMatch(file -> file.type == KycDocument.Type.TRADE_REGISTER))
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "National ID and trade register documents are required");
        }
        reviews.save(new KycReview(id, request.reviewerId(), request.decision(), request.comment()));
        merchant.status = request.decision() == KycReview.Decision.APPROVED
            ? Merchant.Status.VERIFIED : Merchant.Status.REJECTED;
        merchant.verifiedAt = merchant.status == Merchant.Status.VERIFIED ? LocalDateTime.now(ZoneOffset.UTC) : null;
        return merchant;
    }
    @GetMapping("/{id}/reviews") public List<KycReview> listReviews(@PathVariable Long id) {
        require(id); return reviews.findByMerchantIdOrderByReviewedAtDesc(id);
    }
    private Merchant require(Long id) { return merchants.findById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant not found")); }
    private void checkUnique(MerchantRequest request, Long currentId) {
        String nationalId = request.nationalId().trim().toUpperCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (merchants.findByNationalId(nationalId).filter(m -> !m.id.equals(currentId)).isPresent()
            || merchants.findByEmail(email).filter(m -> !m.id.equals(currentId)).isPresent()
            || request.keycloakUserId() != null && merchants.findByKeycloakUserId(request.keycloakUserId())
                .filter(m -> !m.id.equals(currentId)).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "National ID or email already exists");
    }
}
