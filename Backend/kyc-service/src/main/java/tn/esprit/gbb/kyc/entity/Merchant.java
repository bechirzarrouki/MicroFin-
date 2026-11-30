package tn.esprit.gbb.kyc.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
public class Merchant {
    public enum Status { PENDING_VERIFICATION, VERIFIED, REJECTED, SUSPENDED }
    public enum Sector { GROCERY, CRAFTS, SERVICES, RETAIL }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false, length = 100) public String firstName;
    @Column(nullable = false, length = 100) public String lastName;
    @Column(nullable = false, unique = true, length = 40) public String nationalId;
    @Column(nullable = false, unique = true, length = 180) public String email;
    @Column(nullable = false, length = 40) public String phone;
    @Column(nullable = false, length = 180) public String businessName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) public Sector sector;
    @Column(nullable = false) public String address;
    @Column(length = 100) public String keycloakUserId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) public Status status;
    @Column(nullable = false) public LocalDateTime createdAt;
    public LocalDateTime verifiedAt;

    protected Merchant() { }
    public Merchant(String firstName, String lastName, String nationalId, String email, String phone,
                    String businessName, Sector sector, String address, String keycloakUserId) {
        update(firstName, lastName, nationalId, email, phone, businessName, sector, address);
        this.keycloakUserId = keycloakUserId;
        this.status = Status.PENDING_VERIFICATION;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
    public void update(String firstName, String lastName, String nationalId, String email, String phone,
                       String businessName, Sector sector, String address) {
        this.firstName = firstName.trim(); this.lastName = lastName.trim();
        this.nationalId = nationalId.trim().toUpperCase(); this.email = email.trim().toLowerCase();
        this.phone = phone.trim(); this.businessName = businessName.trim();
        this.sector = sector; this.address = address.trim();
    }
}
