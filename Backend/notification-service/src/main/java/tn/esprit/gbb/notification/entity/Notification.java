package tn.esprit.gbb.notification.entity;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("notifications")
public class Notification {
    public enum Type { PAYMENT_RECEIVED, LOAN_UPDATE, KYC_UPDATE, FRAUD_ALERT, WALLET_UPDATE }
    public enum Channel { WEBSOCKET, EMAIL }
    public enum Status { PENDING, SENT, FAILED, READ }
    @Id public String id;
    @Indexed public Long recipientId;
    public Type type;
    public Channel channel;
    public String title;
    public String message;
    public Status status;
    @Indexed(unique = true) public String sourceEventId;
    public Instant createdAt;
    public Instant sentAt;
    public Instant readAt;
    public Notification() { }
    public Notification(Long recipientId, Type type, String title, String message, String sourceEventId) {
        this.recipientId = recipientId; this.type = type; this.channel = Channel.WEBSOCKET;
        this.title = title; this.message = message; this.sourceEventId = sourceEventId;
        this.status = Status.PENDING; this.createdAt = Instant.now();
    }
}
