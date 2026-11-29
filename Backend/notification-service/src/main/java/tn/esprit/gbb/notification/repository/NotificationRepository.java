package tn.esprit.gbb.notification.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.notification.entity.Notification;
public interface NotificationRepository extends MongoRepository<Notification, String> {
    Optional<Notification> findBySourceEventId(String sourceEventId);
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
}
