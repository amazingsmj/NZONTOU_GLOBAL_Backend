package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.domain.enums.ListingStatus;
import cm.nzountou.global.domain.enums.PillarCode;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "listings")
public class ListingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "slug", nullable = false, unique = true, length = 220)
    private String slug;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "pillar", nullable = false)
    private PillarCode pillar;

    @Column(name = "subtype", nullable = false, length = 40)
    private String subtype;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description = "";

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "commission_fcfa", nullable = false)
    private long commissionFcfa = 0L;

    @Column(name = "city", nullable = false, length = 60)
    private String city = "Yaoundé";

    @Column(name = "neighborhood", nullable = false, length = 80)
    private String neighborhood = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ListingStatus status = ListingStatus.PENDING;

    @Column(name = "stock_total")
    private Integer stockTotal;

    @Column(name = "stock_remaining")
    private Integer stockRemaining;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes_json", nullable = false)
    private Map<String, Object> attributesJson = new HashMap<>();

    @Column(name = "wa_clicks", nullable = false)
    private int waClicks = 0;

    @Column(name = "last_confirmed_at", nullable = false)
    private Instant lastConfirmedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (lastConfirmedAt == null) lastConfirmedAt = now;
        updatedAt = now;
        if (attributesJson == null) attributesJson = new HashMap<>();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getRefCode() { return refCode; }
    public void setRefCode(String refCode) { this.refCode = refCode; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public UUID getOwnerId() { return ownerId; }
    public void setOwnerId(UUID ownerId) { this.ownerId = ownerId; }
    public PillarCode getPillar() { return pillar; }
    public void setPillar(PillarCode pillar) { this.pillar = pillar; }
    public String getSubtype() { return subtype; }
    public void setSubtype(String subtype) { this.subtype = subtype; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public long getCommissionFcfa() { return commissionFcfa; }
    public void setCommissionFcfa(long commissionFcfa) { this.commissionFcfa = commissionFcfa; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public ListingStatus getStatus() { return status; }
    public void setStatus(ListingStatus status) { this.status = status; }
    public Integer getStockTotal() { return stockTotal; }
    public void setStockTotal(Integer stockTotal) { this.stockTotal = stockTotal; }
    public Integer getStockRemaining() { return stockRemaining; }
    public void setStockRemaining(Integer stockRemaining) { this.stockRemaining = stockRemaining; }
    public Map<String, Object> getAttributesJson() { return attributesJson; }
    public void setAttributesJson(Map<String, Object> attributesJson) { this.attributesJson = attributesJson; }
    public int getWaClicks() { return waClicks; }
    public void setWaClicks(int waClicks) { this.waClicks = waClicks; }
    public Instant getLastConfirmedAt() { return lastConfirmedAt; }
    public void setLastConfirmedAt(Instant lastConfirmedAt) { this.lastConfirmedAt = lastConfirmedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
