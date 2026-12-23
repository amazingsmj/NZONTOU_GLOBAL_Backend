package cm.nzountou.global.modules.events;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.ModerationOfferProvider;
import cm.nzountou.global.common.OfferCodeUtils;
import cm.nzountou.global.common.OfferOwnershipProvider;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
import cm.nzountou.global.modules.iam.LoginSecurityGuard;
import cm.nzountou.global.modules.outbox.OfferFeedProjectionEvent;
import cm.nzountou.global.modules.outbox.OutboxPublisher;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class EventsService implements OfferOwnershipProvider, ModerationOfferProvider {

    private static final EnumSet<EventOfferStatus> PUBLIC_STATUSES = EnumSet.of(
            EventOfferStatus.ACTIVE, EventOfferStatus.FULL, EventOfferStatus.CLOSED
    );

    private final EventOfferRepository offerRepository;
    private final EventRegistrationRepository registrationRepository;
    private final OutboxPublisher outboxPublisher;
    private final LoginSecurityGuard loginSecurityGuard;

    public EventsService(
            EventOfferRepository offerRepository,
            EventRegistrationRepository registrationRepository,
            OutboxPublisher outboxPublisher,
            LoginSecurityGuard loginSecurityGuard
    ) {
        this.offerRepository = offerRepository;
        this.registrationRepository = registrationRepository;
        this.outboxPublisher = outboxPublisher;
        this.loginSecurityGuard = loginSecurityGuard;
    }

    @Transactional
    public EventsDtos.EventOfferResponse create(AuthenticatedUser principal, EventsDtos.CreateEventOfferRequest req) {
        EventOfferEntity offer = new EventOfferEntity();
        offer.setRefCode(OfferCodeUtils.generateRefCode("EVT"));
        offer.setOwnerUserId(principal.id());
        offer.setCategory(req.category());
        offer.setTitle(req.title().trim());
        offer.setDescription(req.description().trim());
        offer.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Yaoundé");
        offer.setVenue(req.venue());
        offer.setEventDate(req.eventDate());
        offer.setPriceFcfa(req.priceFcfa());
        offer.setCapacity(req.capacity());
        offer.setSeatsRemaining(req.capacity());
        offer.setStatus(principal.isAdminOrAbove() ? EventOfferStatus.ACTIVE : EventOfferStatus.PENDING);

        EventOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferCreated", toProjection(saved));
        return EventsDtos.EventOfferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<EventsDtos.EventOfferResponse> search(EventCategory category, String city, int page, int size) {
        Specification<EventOfferEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(root.get("status").in(PUBLIC_STATUSES));
            if (category != null) list.add(cb.equal(root.get("category"), category));
            if (city != null && !city.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(list.toArray(Predicate[]::new));
        };
        return offerRepository.findAll(spec, PageRequest.of(Math.min(Math.max(page, 0), 1000), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "updatedAt")))
                .stream()
                .map(EventsDtos.EventOfferResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventsDtos.EventOfferResponse getByRefCode(String refCode, AuthenticatedUser principal) {
        EventOfferEntity offer = offerRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        boolean privileged = OfferCodeUtils.canSeeCommission(principal, offer.getOwnerUserId());
        if (!PUBLIC_STATUSES.contains(offer.getStatus()) && !privileged) {
            throw new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable");
        }
        return EventsDtos.EventOfferResponse.from(offer);
    }

    @Transactional
    public EventsDtos.EventOfferResponse update(UUID id, AuthenticatedUser principal, EventsDtos.UpdateEventOfferRequest req) {
        EventOfferEntity offer = offerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (offer.getStatus() == EventOfferStatus.CLOSED || offer.getStatus() == EventOfferStatus.REJECTED) {
                throw new DomainException(HttpStatus.CONFLICT, "OFFER_IMMUTABLE_STATE", "Cet événement ne peut plus être modifié");
            }
            if (offer.getStatus() == EventOfferStatus.ACTIVE || offer.getStatus() == EventOfferStatus.FULL) {
                offer.setStatus(EventOfferStatus.PENDING);
            }
        }
        if (req.category() != null) offer.setCategory(req.category());
        if (req.title() != null && !req.title().isBlank()) offer.setTitle(req.title().trim());
        if (req.description() != null && !req.description().isBlank()) offer.setDescription(req.description().trim());
        if (req.city() != null && !req.city().isBlank()) offer.setCity(req.city().trim());
        if (req.venue() != null) offer.setVenue(req.venue().isBlank() ? null : req.venue().trim());
        if (req.eventDate() != null) offer.setEventDate(req.eventDate());
        if (req.priceFcfa() != null) offer.setPriceFcfa(req.priceFcfa());
        if (req.capacity() != null) {
            int taken = 0;
            if (offer.getCapacity() != null && offer.getSeatsRemaining() != null) {
                taken = Math.max(0, offer.getCapacity() - offer.getSeatsRemaining());
            }
            if (req.capacity() < taken) {
                throw new DomainException(HttpStatus.CONFLICT, "CAPACITY_BELOW_RESERVED", "La capacité ne peut pas être inférieure aux places déjà réservées (" + taken + ")");
            }
            offer.setCapacity(req.capacity());
            int remaining = req.capacity() - taken;
            offer.setSeatsRemaining(remaining);
            if (remaining == 0 && offer.getStatus() == EventOfferStatus.ACTIVE) {
                offer.setStatus(EventOfferStatus.FULL);
            } else if (remaining > 0 && offer.getStatus() == EventOfferStatus.FULL) {
                offer.setStatus(EventOfferStatus.ACTIVE);
            }
        }

        EventOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferUpdated", toProjection(saved));
        return EventsDtos.EventOfferResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id, AuthenticatedUser principal) {
        EventOfferEntity offer = offerRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());
        if (!registrationRepository.findByEventOfferId(id).isEmpty()) {
            throw new DomainException(HttpStatus.CONFLICT, "EVENT_HAS_REGISTRATIONS", "Impossible de supprimer un événement ayant des inscriptions");
        }
        outboxPublisher.publishOfferProjection("OfferDeleted", new OfferFeedProjectionEvent(
                offer.getId(), "EVENTS", offer.getRefCode(), OfferCodeUtils.buildSlug(offer.getTitle(), offer.getRefCode()),
                offer.getOwnerUserId(), offer.getTitle(), OfferCodeUtils.summarize(offer.getDescription(), offer.getTitle()),
                offer.getPriceFcfa(), offer.getCity(), offer.getVenue(), null, "DELETED", Instant.now()
        ));
        offerRepository.delete(offer);
    }

    @Transactional(readOnly = true)
    public List<EventsDtos.RegistrationResponse> listRegistrations(UUID eventId, AuthenticatedUser principal) {
        EventOfferEntity offer = offerRepository.findById(eventId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());
        return registrationRepository.findByEventOfferId(eventId).stream()
                .map(EventsDtos.RegistrationResponse::from)
                .toList();
    }

    @Transactional
    public EventsDtos.RegistrationResponse verifyAndCheckInQr(String qrCodeToken, AuthenticatedUser principal) {
        EventRegistrationEntity reg = registrationRepository.findByQrCodeToken(qrCodeToken.trim())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "QR_NOT_FOUND", "Billet QR introuvable"));
        EventOfferEntity offer = offerRepository.findById(reg.getEventOfferId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre associée introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (reg.getStatus() == RegistrationStatus.CHECKED_IN) {
            throw new DomainException(HttpStatus.CONFLICT, "ALREADY_CHECKED_IN", "Ce billet QR a déjà été validé");
        }
        if (reg.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new DomainException(HttpStatus.CONFLICT, "REGISTRATION_NOT_CONFIRMED", "Seule une inscription confirmée peut être validée à l'entrée");
        }
        reg.setStatus(RegistrationStatus.CHECKED_IN);
        return EventsDtos.RegistrationResponse.from(registrationRepository.save(reg));
    }

    @Transactional
    public EventsDtos.EventOfferResponse updateStatus(UUID id, AuthenticatedUser principal, EventOfferStatus target) {
        EventOfferEntity offer = offerRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (offer.getStatus() != EventOfferStatus.ACTIVE || target != EventOfferStatus.CLOSED) {
                throw new DomainException(HttpStatus.FORBIDDEN, "INVALID_PARTNER_TRANSITION", "Transition non autorisée sans validation admin");
            }
        }
        if (target == EventOfferStatus.ACTIVE && offer.getSeatsRemaining() != null && offer.getSeatsRemaining() <= 0) {
            throw new DomainException(HttpStatus.CONFLICT, "NO_SEATS_REMAINING", "Impossible d'activer un événement sans places disponibles");
        }
        offer.setStatus(target);
        EventOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(saved));
        return EventsDtos.EventOfferResponse.from(saved);
    }

    @Transactional
    public EventsDtos.RegistrationResponse register(
            String refCode,
            EventsDtos.RegisterEventRequest req,
            AuthenticatedUser principal,
            String ipAddress
    ) {
        String safeIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress.trim() : "unknown";
        loginSecurityGuard.checkRateLimit("evt:reg:ip:" + safeIp, 10, 900L);

        EventOfferEntity offer = offerRepository.findByRefCodeForUpdate(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre événement introuvable"));
        if (offer.getStatus() != EventOfferStatus.ACTIVE) {
            throw new DomainException(HttpStatus.CONFLICT, "EVENT_UNAVAILABLE", "Cette offre n'est plus ouverte aux réservations");
        }
        String cleanPhone = req.attendeePhone().trim();
        if (registrationRepository.existsByEventOfferIdAndAttendeePhoneAndStatusIn(
                offer.getId(), cleanPhone, EnumSet.of(RegistrationStatus.REQUESTED, RegistrationStatus.CONFIRMED))) {
            throw new DomainException(HttpStatus.CONFLICT, "ALREADY_REGISTERED", "Une inscription active existe déjà pour ce numéro sur cet événement");
        }
        if (offer.getSeatsRemaining() != null) {
            if (offer.getSeatsRemaining() < req.seatsCount()) {
                throw new DomainException(HttpStatus.CONFLICT, "INSUFFICIENT_SEATS", "Places restantes insuffisantes");
            }
            int remaining = offer.getSeatsRemaining() - req.seatsCount();
            offer.setSeatsRemaining(remaining);
            if (remaining == 0) {
                offer.setStatus(EventOfferStatus.FULL);
            }
            offerRepository.save(offer);
            outboxPublisher.publishOfferProjection("EventSeatsUpdated", toProjection(offer));
        }

        EventRegistrationEntity reg = new EventRegistrationEntity();
        reg.setEventOfferId(offer.getId());
        if (principal != null) {
            reg.setAttendeeUserId(principal.id());
        }
        reg.setAttendeeName(req.attendeeName().trim());
        reg.setAttendeePhone(cleanPhone);
        reg.setSeatsCount(req.seatsCount());
        reg.setStatus(RegistrationStatus.REQUESTED);
        return EventsDtos.RegistrationResponse.from(registrationRepository.save(reg));
    }

    @Transactional
    public EventsDtos.RegistrationResponse confirmRegistration(UUID registrationId, AuthenticatedUser principal) {
        EventRegistrationEntity reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", "Inscription introuvable"));
        EventOfferEntity offer = offerRepository.findById(reg.getEventOfferId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre associée introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (offer.getStatus() != EventOfferStatus.ACTIVE && offer.getStatus() != EventOfferStatus.FULL) {
            throw new DomainException(HttpStatus.CONFLICT, "EVENT_UNAVAILABLE", "Impossible de confirmer une inscription sur un événement clos ou rejeté");
        }
        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new DomainException(HttpStatus.CONFLICT, "REGISTRATION_CANCELLED", "Inscription annulée");
        }
        reg.setStatus(RegistrationStatus.CONFIRMED);
        if (reg.getQrCodeToken() == null) {
            reg.setQrCodeToken("NG-QR-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        }
        return EventsDtos.RegistrationResponse.from(registrationRepository.save(reg));
    }

    @Transactional
    public EventsDtos.RegistrationResponse cancelRegistration(UUID registrationId, AuthenticatedUser principal) {
        if (principal == null) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentification requise");
        }
        EventRegistrationEntity reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", "Inscription introuvable"));
        EventOfferEntity offer = offerRepository.findByIdForUpdate(reg.getEventOfferId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Offre associée introuvable"));

        boolean isAttendee = reg.getAttendeeUserId() != null && reg.getAttendeeUserId().equals(principal.id());
        boolean isOwnerOrAdmin = principal.isAdminOrAbove() || principal.id().equals(offer.getOwnerUserId());
        if (!isAttendee && !isOwnerOrAdmin) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous ne pouvez pas annuler cette inscription");
        }
        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new DomainException(HttpStatus.CONFLICT, "ALREADY_CANCELLED", "Inscription déjà annulée");
        }

        reg.setStatus(RegistrationStatus.CANCELLED);
        EventRegistrationEntity savedReg = registrationRepository.save(reg);

        if (offer.getSeatsRemaining() != null) {
            int restored = offer.getSeatsRemaining() + reg.getSeatsCount();
            if (offer.getCapacity() != null) {
                restored = Math.min(restored, offer.getCapacity());
            }
            offer.setSeatsRemaining(restored);
            if (offer.getStatus() == EventOfferStatus.FULL && restored > 0) {
                offer.setStatus(EventOfferStatus.ACTIVE);
            }
            offerRepository.save(offer);
            outboxPublisher.publishOfferProjection("EventSeatsUpdated", toProjection(offer));
        }
        return EventsDtos.RegistrationResponse.from(savedReg);
    }

    @Override
    public String domainName() {
        return "EVENTS";
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerUserId(UUID entityId) {
        return offerRepository.findById(entityId).map(EventOfferEntity::getOwnerUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModerationOfferSummary> findByStatus(String status, int limit) {
        EventOfferStatus parsed;
        try {
            parsed = EventOfferStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
        int capped = Math.min(Math.max(limit, 1), 100);
        return offerRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("status"), parsed),
                        PageRequest.of(0, capped, Sort.by(Sort.Direction.DESC, "updatedAt"))
                )
                .stream()
                .map(e -> new ModerationOfferSummary(
                        e.getId(), "EVENTS", e.getRefCode(), e.getOwnerUserId(),
                        e.getTitle(), e.getCity(), e.getPriceFcfa(), e.getStatus().name(), e.getUpdatedAt()
                ))
                .toList();
    }

    private OfferFeedProjectionEvent toProjection(EventOfferEntity e) {
        Instant expires = e.getEventDate() != null ? e.getEventDate() : Instant.now().plus(Duration.ofDays(30));
        return new OfferFeedProjectionEvent(
                e.getId(),
                "EVENTS",
                e.getRefCode(),
                OfferCodeUtils.buildSlug(e.getTitle(), e.getRefCode()),
                e.getOwnerUserId(),
                e.getTitle(),
                OfferCodeUtils.summarize(e.getDescription(), e.getTitle()),
                e.getPriceFcfa(),
                e.getCity(),
                e.getVenue(),
                null,
                e.getStatus().name(),
                expires
        );
    }
}
