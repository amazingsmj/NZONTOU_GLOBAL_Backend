package cm.nzountou.global.modules.feed;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "feed_db", name = "alerts")
public class AlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "pillar")
    private PillarCode pillar;

    @Column(name = "city", length = 60)
    private String city;

    @Column(name = "max_price_fcfa")
    private Long maxPriceFcfa;

    @Column(name = "keyword", length = 100)
    private String keyword;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private AlertChannel channel = AlertChannel.WHATSAPP;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public PillarCode getPillar() { return pillar; }
    public void setPillar(PillarCode pillar) { this.pillar = pillar; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Long getMaxPriceFcfa() { return maxPriceFcfa; }
    public void setMaxPriceFcfa(Long maxPriceFcfa) { this.maxPriceFcfa = maxPriceFcfa; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public AlertChannel getChannel() { return channel; }
    public void setChannel(AlertChannel channel) { this.channel = channel; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
