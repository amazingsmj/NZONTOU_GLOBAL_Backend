package cm.nzountou.global.modules.events;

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
@Table(schema = "events_db", name = "event_registrations")
public class EventRegistrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_offer_id", nullable = false)
    private UUID eventOfferId;

    @Column(name = "attendee_user_id")
    private UUID attendeeUserId;

    @Column(name = "attendee_name", nullable = false, length = 120)
    private String attendeeName;

    @Column(name = "attendee_phone", nullable = false, length = 20)
    private String attendeePhone;

    @Column(name = "seats_count", nullable = false)
    private short seatsCount = 1;

    @Column(name = "qr_code_token", unique = true, length = 128)
    private String qrCodeToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RegistrationStatus status = RegistrationStatus.REQUESTED;

    public UUID getId() { return id; }
    public UUID getEventOfferId() { return eventOfferId; }
    public void setEventOfferId(UUID eventOfferId) { this.eventOfferId = eventOfferId; }
    public UUID getAttendeeUserId() { return attendeeUserId; }
    public void setAttendeeUserId(UUID attendeeUserId) { this.attendeeUserId = attendeeUserId; }
    public String getAttendeeName() { return attendeeName; }
    public void setAttendeeName(String attendeeName) { this.attendeeName = attendeeName; }
    public String getAttendeePhone() { return attendeePhone; }
    public void setAttendeePhone(String attendeePhone) { this.attendeePhone = attendeePhone; }
    public short getSeatsCount() { return seatsCount; }
    public void setSeatsCount(short seatsCount) { this.seatsCount = seatsCount; }
    public String getQrCodeToken() { return qrCodeToken; }
    public void setQrCodeToken(String qrCodeToken) { this.qrCodeToken = qrCodeToken; }
    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }
}
