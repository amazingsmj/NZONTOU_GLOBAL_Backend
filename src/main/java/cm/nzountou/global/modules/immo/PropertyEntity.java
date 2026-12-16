package cm.nzountou.global.modules.immo;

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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "immo_db", name = "properties")
public class PropertyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private ImmoCategory category;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "city", nullable = false, length = 60)
    private String city = "Yaoundé";

    @Column(name = "neighborhood", nullable = false, length = 80)
    private String neighborhood;

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "price_per_sqm_fcfa")
    private Integer pricePerSqmFcfa;

    @Column(name = "commission_fcfa", nullable = false)
    private long commissionFcfa = 0L;

    @Column(name = "area_sqm", precision = 12, scale = 2)
    private BigDecimal areaSqm;

    @Column(name = "is_subdividable", nullable = false)
    private boolean subdividable = false;

    @Column(name = "monthly_rent_fcfa")
    private Long monthlyRentFcfa;

    @Enumerated(EnumType.STRING)
    @Column(name = "title_status", nullable = false)
    private LandTitleStatus titleStatus;

    @Column(name = "single_signatory", nullable = false)
    private boolean singleSignatory = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ImmoOfferStatus status = ImmoOfferStatus.PENDING;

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
    public ImmoCategory getCategory() { return category; }
    public void setCategory(ImmoCategory category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public Integer getPricePerSqmFcfa() { return pricePerSqmFcfa; }
    public void setPricePerSqmFcfa(Integer pricePerSqmFcfa) { this.pricePerSqmFcfa = pricePerSqmFcfa; }
    public long getCommissionFcfa() { return commissionFcfa; }
    public void setCommissionFcfa(long commissionFcfa) { this.commissionFcfa = commissionFcfa; }
    public BigDecimal getAreaSqm() { return areaSqm; }
    public void setAreaSqm(BigDecimal areaSqm) { this.areaSqm = areaSqm; }
    public boolean isSubdividable() { return subdividable; }
    public void setSubdividable(boolean subdividable) { this.subdividable = subdividable; }
    public Long getMonthlyRentFcfa() { return monthlyRentFcfa; }
    public void setMonthlyRentFcfa(Long monthlyRentFcfa) { this.monthlyRentFcfa = monthlyRentFcfa; }
    public LandTitleStatus getTitleStatus() { return titleStatus; }
    public void setTitleStatus(LandTitleStatus titleStatus) { this.titleStatus = titleStatus; }
    public boolean isSingleSignatory() { return singleSignatory; }
    public void setSingleSignatory(boolean singleSignatory) { this.singleSignatory = singleSignatory; }
    public ImmoOfferStatus getStatus() { return status; }
    public void setStatus(ImmoOfferStatus status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
