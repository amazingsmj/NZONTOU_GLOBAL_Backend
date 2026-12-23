package cm.nzountou.global.modules.travel;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.ModerationOfferProvider;
import cm.nzountou.global.common.OfferCodeUtils;
import cm.nzountou.global.common.OfferOwnershipProvider;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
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
public class TravelService implements OfferOwnershipProvider, ModerationOfferProvider {

    private static final EnumSet<TravelOfferStatus> PUBLIC_STATUSES = EnumSet.of(
            TravelOfferStatus.ACTIVE, TravelOfferStatus.CLOSED
    );

    private final TravelOfferRepository offerRepository;
    private final TravelFileRepository fileRepository;
    private final OutboxPublisher outboxPublisher;

    public TravelService(
            TravelOfferRepository offerRepository,
            TravelFileRepository fileRepository,
            OutboxPublisher outboxPublisher
    ) {
        this.offerRepository = offerRepository;
        this.fileRepository = fileRepository;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public TravelDtos.TravelOfferResponse create(AuthenticatedUser principal, TravelDtos.CreateTravelOfferRequest req) {
        TravelOfferEntity offer = new TravelOfferEntity();
        offer.setRefCode(OfferCodeUtils.generateRefCode("TRV"));
        offer.setOwnerUserId(principal.id());
        offer.setProgramType(req.programType());
        offer.setTitle(req.title().trim());
        offer.setDescription(req.description().trim());
        offer.setDestinationCountry(req.destinationCountry().trim());
        offer.setDepartureCity(req.departureCity() != null && !req.departureCity().isBlank() ? req.departureCity().trim() : "Yaoundé");
        offer.setEligibilityLevel(req.eligibilityLevel());
        offer.setRequiredDocs(req.requiredDocs());
        offer.setPriceFcfa(req.priceFcfa());
        offer.setInstallmentAllowed(req.installmentAllowed());
        offer.setStatus(principal.isAdminOrAbove() ? TravelOfferStatus.ACTIVE : TravelOfferStatus.PENDING);

        TravelOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferCreated", toProjection(saved));
        return TravelDtos.TravelOfferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TravelDtos.TravelOfferResponse> search(
            ProgramType programType,
            String destinationCountry,
            String departureCity,
            int page,
            int size
    ) {
        Specification<TravelOfferEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(root.get("status").in(PUBLIC_STATUSES));
            if (programType != null) list.add(cb.equal(root.get("programType"), programType));
            if (destinationCountry != null && !destinationCountry.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("destinationCountry")), destinationCountry.trim().toLowerCase(Locale.ROOT)));
            }
            if (departureCity != null && !departureCity.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("departureCity")), departureCity.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(list.toArray(Predicate[]::new));
        };
        return offerRepository.findAll(spec, PageRequest.of(Math.min(Math.max(page, 0), 1000), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "updatedAt")))
                .stream()
                .map(TravelDtos.TravelOfferResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TravelDtos.TravelOfferResponse getByRefCode(String refCode, AuthenticatedUser principal) {
        TravelOfferEntity offer = offerRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        boolean privileged = OfferCodeUtils.canSeeCommission(principal, offer.getOwnerUserId());
        if (!PUBLIC_STATUSES.contains(offer.getStatus()) && !privileged) {
            throw new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable");
        }
        return TravelDtos.TravelOfferResponse.from(offer);
    }

    @Transactional
    public TravelDtos.TravelOfferResponse update(UUID id, AuthenticatedUser principal, TravelDtos.UpdateTravelOfferRequest req) {
        TravelOfferEntity offer = offerRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (offer.getStatus() == TravelOfferStatus.CLOSED || offer.getStatus() == TravelOfferStatus.REJECTED) {
                throw new DomainException(HttpStatus.CONFLICT, "OFFER_IMMUTABLE_STATE", "Cette offre ne peut plus être modifiée");
            }
            if (offer.getStatus() == TravelOfferStatus.ACTIVE) {
                offer.setStatus(TravelOfferStatus.PENDING);
            }
        }
        if (req.programType() != null) offer.setProgramType(req.programType());
        if (req.title() != null && !req.title().isBlank()) offer.setTitle(req.title().trim());
        if (req.description() != null && !req.description().isBlank()) offer.setDescription(req.description().trim());
        if (req.destinationCountry() != null && !req.destinationCountry().isBlank()) offer.setDestinationCountry(req.destinationCountry().trim());
        if (req.departureCity() != null && !req.departureCity().isBlank()) offer.setDepartureCity(req.departureCity().trim());
        if (req.eligibilityLevel() != null) offer.setEligibilityLevel(req.eligibilityLevel());
        if (req.requiredDocs() != null) offer.setRequiredDocs(req.requiredDocs());
        if (req.priceFcfa() != null) offer.setPriceFcfa(req.priceFcfa());
        if (req.installmentAllowed() != null) offer.setInstallmentAllowed(req.installmentAllowed());

        TravelOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferUpdated", toProjection(saved));
        return TravelDtos.TravelOfferResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id, AuthenticatedUser principal) {
        TravelOfferEntity offer = offerRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());
        if (!fileRepository.findByTravelOfferIdOrderByUpdatedAtDesc(id).isEmpty()) {
            throw new DomainException(HttpStatus.CONFLICT, "TRAVEL_HAS_FILES", "Impossible de supprimer une offre contenant des dossiers candidats");
        }
        outboxPublisher.publishOfferProjection("OfferDeleted", new OfferFeedProjectionEvent(
                offer.getId(), "TRAVEL", offer.getRefCode(), OfferCodeUtils.buildSlug(offer.getTitle(), offer.getRefCode()),
                offer.getOwnerUserId(), offer.getTitle(), OfferCodeUtils.summarize(offer.getDescription(), offer.getTitle()),
                offer.getPriceFcfa(), offer.getDepartureCity(), offer.getDestinationCountry(), null, "DELETED", Instant.now()
        ));
        offerRepository.delete(offer);
    }

    @Transactional
    public TravelDtos.TravelOfferResponse updateStatus(UUID id, AuthenticatedUser principal, TravelOfferStatus target) {
        TravelOfferEntity offer = offerRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            TravelOfferStatus cur = offer.getStatus();
            if (cur != TravelOfferStatus.ACTIVE || target != TravelOfferStatus.CLOSED) {
                throw new DomainException(HttpStatus.FORBIDDEN, "INVALID_PARTNER_TRANSITION", "Transition non autorisée sans validation admin");
            }
        }
        offer.setStatus(target);
        TravelOfferEntity saved = offerRepository.save(offer);
        outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(saved));
        return TravelDtos.TravelOfferResponse.from(saved);
    }

    @Override
    public String domainName() {
        return "TRAVEL";
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerUserId(UUID entityId) {
        return offerRepository.findById(entityId).map(TravelOfferEntity::getOwnerUserId);
    }

    @Transactional
    public TravelDtos.TravelFileResponse createFile(
            String refCode,
            TravelDtos.CreateTravelFileRequest req,
            AuthenticatedUser principal
    ) {
        TravelOfferEntity offer = offerRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        if (offer.getStatus() != TravelOfferStatus.ACTIVE) {
            throw new DomainException(HttpStatus.CONFLICT, "TRAVEL_UNAVAILABLE", "Cette offre n'accepte plus de dossiers");
        }
        TravelFileEntity file = new TravelFileEntity();
        file.setTravelOfferId(offer.getId());
        if (principal != null) {
            file.setApplicantUserId(principal.id());
        }
        file.setApplicantName(req.applicantName().trim());
        file.setApplicantPhone(req.applicantPhone().trim());
        file.setStage(FileStage.INQUIRY);
        return TravelDtos.TravelFileResponse.from(fileRepository.save(file));
    }

    @Transactional(readOnly = true)
    public List<TravelDtos.TravelFileResponse> listFiles(UUID offerId, AuthenticatedUser principal) {
        TravelOfferEntity offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre voyage introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());
        return fileRepository.findByTravelOfferIdOrderByUpdatedAtDesc(offerId)
                .stream()
                .map(TravelDtos.TravelFileResponse::from)
                .toList();
    }

    @Transactional
    public TravelDtos.TravelFileResponse updateFileStage(UUID fileId, AuthenticatedUser principal, FileStage stage) {
        TravelFileEntity file = fileRepository.findById(fileId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_FILE_NOT_FOUND", "Dossier voyage introuvable"));
        TravelOfferEntity offer = offerRepository.findById(file.getTravelOfferId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TRAVEL_NOT_FOUND", "Offre associée introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, offer.getOwnerUserId());
        file.setStage(stage);
        return TravelDtos.TravelFileResponse.from(fileRepository.save(file));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModerationOfferSummary> findByStatus(String status, int limit) {
        TravelOfferStatus parsed;
        try {
            parsed = TravelOfferStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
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
                        e.getId(), "TRAVEL", e.getRefCode(), e.getOwnerUserId(),
                        e.getTitle(), e.getDepartureCity(), e.getPriceFcfa(), e.getStatus().name(), e.getUpdatedAt()
                ))
                .toList();
    }

    private OfferFeedProjectionEvent toProjection(TravelOfferEntity t) {
        return new OfferFeedProjectionEvent(
                t.getId(),
                "TRAVEL",
                t.getRefCode(),
                OfferCodeUtils.buildSlug(t.getTitle(), t.getRefCode()),
                t.getOwnerUserId(),
                t.getTitle(),
                OfferCodeUtils.summarize(t.getDescription(), t.getTitle()),
                t.getPriceFcfa(),
                t.getDepartureCity(),
                t.getDestinationCountry(),
                null,
                t.getStatus().name(),
                Instant.now().plus(Duration.ofDays(30))
        );
    }
}
