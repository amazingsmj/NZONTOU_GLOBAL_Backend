package cm.nzountou.global.modules.events;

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
@Table(schema = "events_db", name = "event_offers")
public class EventOfferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ref_code", nullable = false, unique = true, length = 24)
    private String refCode;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private EventCategory category;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "city", nullable = false, length = 60)
    private String city = "Yaoundé";

    @Column(name = "venue", length = 140)
    private String venue;

    @Column(name = "event_date")
    private Instant eventDate;

    @Column(name = "price_fcfa")
    private Long priceFcfa;

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "seats_remaining")
    private Integer seatsRemaining;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EventOfferStatus status = EventOfferStatus.PENDING;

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
    public EventCategory getCategory() { return category; }
    public void setCategory(EventCategory category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public Instant getEventDate() { return eventDate; }
    public void setEventDate(Instant eventDate) { this.eventDate = eventDate; }
    public Long getPriceFcfa() { return priceFcfa; }
    public void setPriceFcfa(Long priceFcfa) { this.priceFcfa = priceFcfa; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public Integer getSeatsRemaining() { return seatsRemaining; }
    public void setSeatsRemaining(Integer seatsRemaining) { this.seatsRemaining = seatsRemaining; }
    public EventOfferStatus getStatus() { return status; }
    public void setStatus(EventOfferStatus status) { this.status = status; }
    public Instant getUpdatedAt() { return updatedAt; }
}
