package cm.nzountou.global.modules.feed;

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
@Table(schema = "feed_db", name = "contact_leads")
public class ContactLeadEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "feed_item_id", nullable = false)
    private UUID feedItemId;

    @Column(name = "buyer_user_id")
    private UUID buyerUserId;

    @Column(name = "partner_user_id", nullable = false)
    private UUID partnerUserId;

    @Column(name = "buyer_phone", length = 20)
    private String buyerPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false)
    private ContactStage stage = ContactStage.PROSPECT;

    @Column(name = "reported_unavailable", nullable = false)
    private boolean reportedUnavailable = false;

    @Column(name = "notes", length = 280)
    private String notes;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getFeedItemId() { return feedItemId; }
    public void setFeedItemId(UUID feedItemId) { this.feedItemId = feedItemId; }
    public UUID getBuyerUserId() { return buyerUserId; }
    public void setBuyerUserId(UUID buyerUserId) { this.buyerUserId = buyerUserId; }
    public UUID getPartnerUserId() { return partnerUserId; }
    public void setPartnerUserId(UUID partnerUserId) { this.partnerUserId = partnerUserId; }
    public String getBuyerPhone() { return buyerPhone; }
    public void setBuyerPhone(String buyerPhone) { this.buyerPhone = buyerPhone; }
    public ContactStage getStage() { return stage; }
    public void setStage(ContactStage stage) { this.stage = stage; }
    public boolean isReportedUnavailable() { return reportedUnavailable; }
    public void setReportedUnavailable(boolean reportedUnavailable) { this.reportedUnavailable = reportedUnavailable; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getUpdatedAt() { return updatedAt; }
}
