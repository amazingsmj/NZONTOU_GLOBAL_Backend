package cm.nzountou.global.modules.ps;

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
@Table(schema = "ps_db", name = "service_packages")
public class ServicePackageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private ServiceCategory category;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "deliverables", nullable = false, columnDefinition = "TEXT")
    private String deliverables;

    @Column(name = "base_price_fcfa")
    private Long basePriceFcfa;

    @Column(name = "delivery_days")
    private Short deliveryDays;

    @Column(name = "city", nullable = false, length = 60)
    private String city = "Yaoundé";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PsOfferStatus status = PsOfferStatus.PENDING;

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
    public ServiceCategory getCategory() { return category; }
    public void setCategory(ServiceCategory category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDeliverables() { return deliverables; }
    public void setDeliverables(String deliverables) { this.deliverables = deliverables; }
    public Long getBasePriceFcfa() { return basePriceFcfa; }
    public void setBasePriceFcfa(Long basePriceFcfa) { this.basePriceFcfa = basePriceFcfa; }
    public Short getDeliveryDays() { return deliveryDays; }
    public void setDeliveryDays(Short deliveryDays) { this.deliveryDays = deliveryDays; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public PsOfferStatus getStatus() { return status; }
    public void setStatus(PsOfferStatus status) { this.status = status; }
    public Instant getUpdatedAt() { return updatedAt; }
}
