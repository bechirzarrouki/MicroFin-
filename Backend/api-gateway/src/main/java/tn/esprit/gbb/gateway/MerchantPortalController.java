package tn.esprit.gbb.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/** Merchant routes derive ownership from the signed token, never from a request parameter. */
@RestController
@RequestMapping("/api/me")
public class MerchantPortalController {
    public record PaymentRequest(@NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        BigDecimal amount, @NotBlank @Pattern(regexp = "MOBILE|QR_CODE|CARD") String channel,
        String customerPhone, String nationalId) { }
    public record LoanRequest(@NotNull @Positive Long productId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal requestedAmount,
        LocalDate dueDate) { }
    public record ProfileRequest(@NotBlank String firstName, @NotBlank String lastName,
        @NotBlank String nationalId, @NotBlank @Email String email, @NotBlank String phone,
        @NotBlank String businessName,
        @NotBlank @Pattern(regexp = "GROCERY|CRAFTS|SERVICES|RETAIL") String sector,
        @NotBlank String address) { }

    private final WebClient kyc;
    private final WebClient wallets;
    private final WebClient transactions;
    private final WebClient scores;
    private final WebClient loans;
    private final WebClient notifications;
    private final ObjectMapper json;

    public MerchantPortalController(WebClient.Builder builder, ObjectMapper json,
            @Value("${microfin.services.kyc:http://kyc-service:8081}") String kycUrl,
            @Value("${microfin.services.wallet:http://wallet-service:8082}") String walletUrl,
            @Value("${microfin.services.transaction:http://transaction-service:8083}") String transactionUrl,
            @Value("${microfin.services.scoring:http://scoring-service:8084}") String scoringUrl,
            @Value("${microfin.services.loan:http://loan-service:8085}") String loanUrl,
            @Value("${microfin.services.notification:http://notification-service:8087}") String notificationUrl) {
        this.kyc = builder.baseUrl(kycUrl).build();
        this.wallets = builder.baseUrl(walletUrl).build();
        this.transactions = builder.baseUrl(transactionUrl).build();
        this.scores = builder.baseUrl(scoringUrl).build();
        this.loans = builder.baseUrl(loanUrl).build();
        this.notifications = builder.baseUrl(notificationUrl).build();
        this.json = json;
    }

    @GetMapping("/profile") public Mono<JsonNode> profile(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt);
    }
    @PostMapping("/profile") public Mono<JsonNode> createProfile(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileRequest request) {
        return post(kyc, "/api/merchants", profileBody(jwt, request));
    }
    @PutMapping("/profile") public Mono<JsonNode> updateProfile(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileRequest request) {
        return merchant(jwt).flatMap(m -> kyc.put().uri("/api/merchants/" + id(m))
            .bodyValue(profileBody(jwt, request)).retrieve()
            .onStatus(HttpStatusCode::isError,
                response -> Mono.error(new ResponseStatusException(response.statusCode())))
            .bodyToMono(JsonNode.class));
    }
    private ObjectNode profileBody(Jwt jwt, ProfileRequest request) {
        ObjectNode body = json.createObjectNode();
        body.put("firstName", request.firstName()); body.put("lastName", request.lastName());
        body.put("nationalId", request.nationalId()); body.put("email", request.email());
        body.put("phone", request.phone()); body.put("businessName", request.businessName());
        body.put("sector", request.sector()); body.put("address", request.address());
        body.put("keycloakUserId", jwt.getSubject());
        return body;
    }
    @GetMapping("/documents") public Mono<JsonNode> documents(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(kyc, "/api/merchants/" + id(m) + "/documents"));
    }
    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<JsonNode> uploadDocument(@AuthenticationPrincipal Jwt jwt,
            @org.springframework.web.bind.annotation.RequestPart("type") String type,
            @org.springframework.web.bind.annotation.RequestPart("file") FilePart file) {
        if (!java.util.Set.of("NATIONAL_ID", "TRADE_REGISTER", "BUSINESS_LICENSE", "PROOF_OF_ADDRESS").contains(type))
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid document type"));
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("type", type);
        body.asyncPart("file", file.content(), DataBuffer.class).filename(file.filename());
        return merchant(jwt).flatMap(m -> kyc.post()
            .uri("/api/merchants/" + id(m) + "/documents/upload")
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(BodyInserters.fromMultipartData(body.build())).retrieve()
            .onStatus(HttpStatusCode::isError,
                response -> Mono.error(new ResponseStatusException(response.statusCode())))
            .bodyToMono(JsonNode.class));
    }
    @GetMapping("/documents/{documentId}/download") public Mono<ResponseEntity<byte[]>> downloadDocument(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long documentId) {
        return merchant(jwt).flatMap(m -> kyc.get()
            .uri("/api/merchants/" + id(m) + "/documents/" + documentId + "/download")
            .retrieve().onStatus(HttpStatusCode::isError,
                response -> Mono.error(new ResponseStatusException(response.statusCode())))
            .toEntity(byte[].class));
    }
    @GetMapping("/wallet") public Mono<JsonNode> wallet(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> walletFor(m));
    }
    @GetMapping("/wallet/operations") public Mono<JsonNode> operations(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> walletFor(m))
            .flatMap(w -> get(wallets, "/api/wallets/" + id(w) + "/operations"));
    }
    @GetMapping("/payments") public Mono<JsonNode> payments(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(transactions, "/api/transactions?merchantId=" + id(m)));
    }
    @PostMapping("/payments") public Mono<JsonNode> createPayment(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PaymentRequest request) {
        return merchant(jwt).flatMap(m -> walletFor(m).flatMap(w -> {
            ObjectNode body = json.createObjectNode();
            body.put("reference", "MERCHANT-" + UUID.randomUUID());
            body.put("merchantId", id(m)); body.put("walletId", id(w));
            body.put("amount", request.amount()); body.put("channel", request.channel());
            if (request.customerPhone() != null) body.put("customerPhone", request.customerPhone());
            if (request.nationalId() != null) body.put("nationalId", request.nationalId());
            return post(transactions, "/api/transactions", body);
        }));
    }
    @GetMapping("/score") public Mono<JsonNode> score(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(scores, "/api/scores/" + id(m)));
    }
    @GetMapping("/loans") public Mono<JsonNode> loans(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(loans, "/api/loans?merchantId=" + id(m)));
    }
    @GetMapping("/loan-products") public Mono<JsonNode> products(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(loans, "/api/loans/products"));
    }
    @PostMapping("/loans") public Mono<JsonNode> requestLoan(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody LoanRequest request) {
        return merchant(jwt).flatMap(m -> walletFor(m).flatMap(w -> {
            ObjectNode body = json.createObjectNode();
            body.put("merchantId", id(m)); body.put("walletId", id(w));
            body.put("productId", request.productId()); body.put("requestedAmount", request.requestedAmount());
            if (request.dueDate() != null) body.put("dueDate", request.dueDate().toString());
            return post(loans, "/api/loans", body);
        }));
    }
    @GetMapping("/notifications") public Mono<JsonNode> notifications(@AuthenticationPrincipal Jwt jwt) {
        return merchant(jwt).flatMap(m -> get(notifications, "/api/notifications?recipientId=" + id(m)));
    }

    private Mono<JsonNode> merchant(Jwt jwt) {
        return get(kyc, "/api/merchants/user/" + jwt.getSubject());
    }
    private Mono<JsonNode> walletFor(JsonNode merchant) {
        return get(wallets, "/api/wallets/merchant/" + id(merchant));
    }
    private static long id(JsonNode value) { return value.path("id").asLong(); }
    private static Mono<JsonNode> get(WebClient client, String path) {
        return client.get().uri(path).retrieve()
            .onStatus(HttpStatusCode::isError, response -> Mono.error(new ResponseStatusException(response.statusCode())))
            .bodyToMono(JsonNode.class);
    }
    private static Mono<JsonNode> post(WebClient client, String path, Object body) {
        return client.post().uri(path).bodyValue(body).retrieve()
            .onStatus(HttpStatusCode::isError, response -> Mono.error(new ResponseStatusException(response.statusCode())))
            .bodyToMono(JsonNode.class);
    }
}
