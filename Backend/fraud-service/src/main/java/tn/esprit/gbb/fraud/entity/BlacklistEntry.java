package tn.esprit.gbb.fraud.entity;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("blacklist_entries")
public class BlacklistEntry {
    @Id public String id;
    @Indexed(unique = true) public String nationalId;
    public String reason;
    public String addedBy;
    public Instant addedAt;
    public BlacklistEntry() { }
    public BlacklistEntry(String nationalId, String reason, String addedBy) {
        this.nationalId = nationalId; this.reason = reason; this.addedBy = addedBy; this.addedAt = Instant.now();
    }
}
