package cm.nzountou.global.modules.events;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class EventsDtos {

    private EventsDtos() {
    }

    public record CreateEventOfferRequest(
            @NotNull EventCategory category,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 5000) String description,
            @Size(max = 60) String city,
            @Size(max = 140) String venue,
            Instant eventDate,
            @Positive Long priceFcfa,
            @Positive Integer capacity
    ) {}

    public record UpdateEventOfferRequest(
            EventCategory category,
            @Size(min = 1, max = 180) String title,
            @Size(min = 1, max = 5000) String description,
            @Size(min = 1, max = 60) String city,
            @Size(max = 140) String venue,
            Instant eventDate,
            @Positive Long priceFcfa,
            @Positive Integer capacity
    ) {}

    public record VerifyQrRequest(
            @NotBlank @Size(max = 128) String qrCodeToken
    ) {}

    public record UpdateEventStatusRequest(
            @NotNull EventOfferStatus status
    ) {}

    public record RegisterEventRequest(
            @NotBlank @Size(max = 120) String attendeeName,
            @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$") String attendeePhone,
            @Min(1) @Max(20) short seatsCount
    ) {}

    public record EventOfferResponse(
            UUID id,
            String refCode,
            UUID ownerUserId,
            EventCategory category,
            String title,
            String description,
            String city,
            String venue,
            Instant eventDate,
            Long priceFcfa,
            Integer capacity,
            Integer seatsRemaining,
            EventOfferStatus status,
            Instant updatedAt
    ) {
        public static EventOfferResponse from(EventOfferEntity e) {
            return new EventOfferResponse(
                    e.getId(), e.getRefCode(), e.getOwnerUserId(), e.getCategory(), e.getTitle(),
                    e.getDescription(), e.getCity(), e.getVenue(), e.getEventDate(), e.getPriceFcfa(),
                    e.getCapacity(), e.getSeatsRemaining(), e.getStatus(), e.getUpdatedAt()
            );
        }
    }

    public record RegistrationResponse(
            UUID id,
            UUID eventOfferId,
            UUID attendeeUserId,
            String attendeeName,
            String attendeePhone,
            short seatsCount,
            String qrCodeToken,
            RegistrationStatus status
    ) {
        public static RegistrationResponse from(EventRegistrationEntity r) {
            return new RegistrationResponse(
                    r.getId(), r.getEventOfferId(), r.getAttendeeUserId(), r.getAttendeeName(),
                    r.getAttendeePhone(), r.getSeatsCount(), r.getQrCodeToken(), r.getStatus()
            );
        }
    }
}
