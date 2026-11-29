package tn.esprit.gbb.notification.entity;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("notification_preferences")
public class NotificationPreference {
    @Id public String id;
    @Indexed(unique = true) public Long userId;
    public boolean emailEnabled;
    public boolean realtimeEnabled;
    public NotificationPreference() { }
    public NotificationPreference(Long userId, boolean emailEnabled, boolean realtimeEnabled) {
        this.userId = userId; this.emailEnabled = emailEnabled; this.realtimeEnabled = realtimeEnabled;
    }
}
