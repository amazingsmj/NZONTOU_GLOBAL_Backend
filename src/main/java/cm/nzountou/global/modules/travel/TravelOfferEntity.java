package cm.nzountou.global.modules.travel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "travel_db", name = "travel_offers")
public class TravelOfferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "program_type", nullable = false)
    private ProgramType programType;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "destination_country", nullable = false, length = 80)
    private String destinationCountry;

    @Column(name = "departure_city", nullable = false, length = 60)
    private String departureCity = "Yaoundé";

    @Column(name = "eligibility_level", length = 120)
    private String eligibilityLevel;

    @Column(name = "required_docs", columnDefinition = "TEXT")
    private String requiredDocs;

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "installment_allowed", nullable = false)
    private boolean installmentAllowed = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TravelOfferStatus status = TravelOfferStatus.PENDING;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRefCode() { return refCode; }
    public void setRefCode(String refCode) { this.refCode = refCode; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(UUID ownerUserId) { this.ownerUserId = ownerUserId; }
    public ProgramType getProgramType() { return programType; }
    public void setProgramType(ProgramType programType) { this.programType = programType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDestinationCountry() { return destinationCountry; }
    public void setDestinationCountry(String destinationCountry) { this.destinationCountry = destinationCountry; }
    public String getDepartureCity() { return departureCity; }
    public void setDepartureCity(String departureCity) { this.departureCity = departureCity; }
    public String getEligibilityLevel() { return eligibilityLevel; }
    public void setEligibilityLevel(String eligibilityLevel) { this.eligibilityLevel = eligibilityLevel; }
    public String getRequiredDocs() { return requiredDocs; }
    public void setRequiredDocs(String requiredDocs) { this.requiredDocs = requiredDocs; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public boolean isInstallmentAllowed() { return installmentAllowed; }
    public void setInstallmentAllowed(boolean installmentAllowed) { this.installmentAllowed = installmentAllowed; }
    public TravelOfferStatus getStatus() { return status; }
    public void setStatus(TravelOfferStatus status) { this.status = status; }
    public Instant getUpdatedAt() { return updatedAt; }
}
