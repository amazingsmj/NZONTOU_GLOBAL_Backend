package cm.nzountou.global.modules.feed;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "feed_db", name = "feed_items")
public class FeedItemEntity {

    @Id
    private UUID id; // Identifiant source partagé (0 FK SQL vers les 5 pôles)

    @Enumerated(EnumType.STRING)
    @Column(name = "pillar", nullable = false)
    private PillarCode pillar;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "slug", nullable = false, unique = true, length = 200)
    private String slug;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "summary", nullable = false, length = 280)
    private String summary;

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "city", nullable = false, length = 60)
    private String city;

    @Column(name = "neighborhood", length = 80)
    private String neighborhood;

    @Column(name = "cover_url", columnDefinition = "TEXT")
    private String coverUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Column(name = "wa_clicks", nullable = false)
    private int waClicks = 0;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "published_at", nullable = false, updatable = false)
    private Instant publishedAt;

    @PrePersist
    void onCreate() {
        if (publishedAt == null) publishedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public PillarCode getPillar() { return pillar; }
    public void setPillar(PillarCode pillar) { this.pillar = pillar; }
    public String getRefCode() { return refCode; }
    public void setRefCode(String refCode) { this.refCode = refCode; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(UUID ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }
    public int getWaClicks() { return waClicks; }
    public void setWaClicks(int waClicks) { this.waClicks = waClicks; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
