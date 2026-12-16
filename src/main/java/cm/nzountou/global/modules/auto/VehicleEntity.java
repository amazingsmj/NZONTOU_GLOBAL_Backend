package cm.nzountou.global.modules.auto;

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
@Table(schema = "auto_db", name = "vehicles")
public class VehicleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private AutoCategory category;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "brand", nullable = false, length = 60)
    private String brand;

    @Column(name = "model", nullable = false, length = 60)
    private String model;

    @Column(name = "model_year")
    private Short modelYear;

    @Column(name = "horsepower_cv")
    private Short horsepowerCv;

    @Enumerated(EnumType.STRING)
    @Column(name = "transmission")
    private TransmissionType transmission;

    @Enumerated(EnumType.STRING)
    @Column(name = "steering")
    private SteeringSide steering;

    @Column(name = "engine_unopened", nullable = false)
    private boolean engineUnopened = false;

    @Column(name = "never_used_as_taxi", nullable = false)
    private boolean neverUsedAsTaxi = false;

    @Column(name = "city", nullable = false, length = 60)
    private String city = "Yaoundé";

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "commission_fcfa", nullable = false)
    private long commissionFcfa = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AutoOfferStatus status = AutoOfferStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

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
    public AutoCategory getCategory() { return category; }
    public void setCategory(AutoCategory category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Short getModelYear() { return modelYear; }
    public void setModelYear(Short modelYear) { this.modelYear = modelYear; }
    public Short getHorsepowerCv() { return horsepowerCv; }
    public void setHorsepowerCv(Short horsepowerCv) { this.horsepowerCv = horsepowerCv; }
    public TransmissionType getTransmission() { return transmission; }
    public void setTransmission(TransmissionType transmission) { this.transmission = transmission; }
    public SteeringSide getSteering() { return steering; }
    public void setSteering(SteeringSide steering) { this.steering = steering; }
    public boolean isEngineUnopened() { return engineUnopened; }
    public void setEngineUnopened(boolean engineUnopened) { this.engineUnopened = engineUnopened; }
    public boolean isNeverUsedAsTaxi() { return neverUsedAsTaxi; }
    public void setNeverUsedAsTaxi(boolean neverUsedAsTaxi) { this.neverUsedAsTaxi = neverUsedAsTaxi; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public long getCommissionFcfa() { return commissionFcfa; }
    public void setCommissionFcfa(long commissionFcfa) { this.commissionFcfa = commissionFcfa; }
    public AutoOfferStatus getStatus() { return status; }
    public void setStatus(AutoOfferStatus status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
