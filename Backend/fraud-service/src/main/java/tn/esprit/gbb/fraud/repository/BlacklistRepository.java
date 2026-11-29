package tn.esprit.gbb.fraud.repository;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.gbb.fraud.entity.BlacklistEntry;
public interface BlacklistRepository extends MongoRepository<BlacklistEntry, String> {
    Optional<BlacklistEntry> findByNationalId(String nationalId);
}
