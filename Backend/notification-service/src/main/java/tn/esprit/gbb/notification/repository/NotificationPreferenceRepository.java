package tn.esprit.gbb.notification.repository;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.notification.entity.NotificationPreference;
public interface NotificationPreferenceRepository extends MongoRepository<NotificationPreference, String> {
    Optional<NotificationPreference> findByUserId(Long userId);
}
