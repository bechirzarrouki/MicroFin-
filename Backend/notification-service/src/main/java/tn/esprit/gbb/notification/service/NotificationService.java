package tn.esprit.gbb.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.gbb.notification.entity.*;
import tn.esprit.gbb.notification.repository.*;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final NotificationPreferenceRepository preferences;
    private final SimpMessagingTemplate messaging;
    private final ObjectMapper json;
    public NotificationService(NotificationRepository notifications, NotificationPreferenceRepository preferences,
                               SimpMessagingTemplate messaging, ObjectMapper json) {
        this.notifications = notifications; this.preferences = preferences;
        this.messaging = messaging; this.json = json;
    }
    public List<Notification> list(Long recipientId) {
        return recipientId == null ? notifications.findAll()
            : notifications.findByRecipientIdOrderByCreatedAtDesc(recipientId);
    }
    public Notification get(String id) { return notifications.findById(id).orElseThrow(
        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found")); }
    public Notification create(Long recipientId, Notification.Type type, String title,
                               String message, String sourceEventId) {
        String key = sourceEventId == null || sourceEventId.isBlank() ? UUID.randomUUID().toString() : sourceEventId;
        Notification existing = notifications.findBySourceEventId(key).orElse(null);
        if (existing != null) return existing;
        Notification saved = notifications.save(new Notification(recipientId, type, title, message, key));
        NotificationPreference preference = preferences.findByUserId(recipientId).orElse(
            new NotificationPreference(recipientId, false, true));
        if (preference.realtimeEnabled) {
            messaging.convertAndSend("/topic/notifications/" + recipientId, saved);
            saved.status = Notification.Status.SENT; saved.sentAt = Instant.now();
            return notifications.save(saved);
        }
        return saved;
    }
    public Notification read(String id) {
        Notification item = get(id); item.status = Notification.Status.READ;
        item.readAt = Instant.now(); return notifications.save(item);
    }
    public void delete(String id) { get(id); notifications.deleteById(id); }
    public NotificationPreference preference(Long userId) {
        return preferences.findByUserId(userId).orElse(new NotificationPreference(userId, false, true));
    }
    public NotificationPreference updatePreference(Long userId, boolean emailEnabled, boolean realtimeEnabled) {
        NotificationPreference item = preference(userId);
        item.emailEnabled = emailEnabled; item.realtimeEnabled = realtimeEnabled;
        return preferences.save(item);
    }
    @KafkaListener(topics = {"merchant-events", "wallet-events", "transaction-events", "scoring-events",
                             "loan-events", "fraud-events"}, groupId = "notification-service")
    public void onEvent(String message) throws Exception {
        JsonNode event = json.readTree(message);
        String eventId = event.path("eventId").asText();
        JsonNode payload = event.path("payload");
        long merchantId = payload.path("merchantId").asLong(0);
        if (merchantId <= 0 || eventId.isBlank()) return;
        String eventType = event.path("eventType").asText();
        Notification.Type type = eventType.startsWith("Transaction") ? Notification.Type.PAYMENT_RECEIVED
            : eventType.startsWith("Loan") || eventType.startsWith("Repayment") ? Notification.Type.LOAN_UPDATE
            : eventType.startsWith("Merchant") ? Notification.Type.KYC_UPDATE
            : eventType.startsWith("Fraud") ? Notification.Type.FRAUD_ALERT
            : Notification.Type.WALLET_UPDATE;
        create(merchantId, type, eventType, eventType + " for merchant #" + merchantId, eventId);
    }
}
