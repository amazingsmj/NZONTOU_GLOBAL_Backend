package cm.nzountou.global.modules.immo;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.ExpirableOfferService;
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
public class ImmoService implements OfferOwnershipProvider, ExpirableOfferService {

    private static final EnumSet<ImmoOfferStatus> PUBLIC_STATUSES = EnumSet.of(
            ImmoOfferStatus.ACTIVE, ImmoOfferStatus.RESERVED, ImmoOfferStatus.SOLD
    );

    private final PropertyRepository repository;
    private final OutboxPublisher outboxPublisher;

    public ImmoService(PropertyRepository repository, OutboxPublisher outboxPublisher) {
        this.repository = repository;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public ImmoDtos.PropertyResponse create(AuthenticatedUser principal, ImmoDtos.CreatePropertyRequest req) {
        PropertyEntity p = new PropertyEntity();
        p.setRefCode(OfferCodeUtils.generateRefCode("IMMO"));
        p.setOwnerUserId(principal.id());
        p.setCategory(req.category());
        p.setTitle(req.title().trim());
        p.setDescription(req.description().trim());
        p.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Yaoundé");
        p.setNeighborhood(req.neighborhood().trim());
        p.setPriceFcfa(req.priceFcfa());
        p.setPricePerSqmFcfa(req.pricePerSqmFcfa());
        p.setCommissionFcfa(req.commissionFcfa() != null ? req.commissionFcfa() : 0L);
        p.setAreaSqm(req.areaSqm());
        p.setSubdividable(req.subdividable());
        p.setMonthlyRentFcfa(req.monthlyRentFcfa());
        p.setTitleStatus(req.titleStatus());
        p.setSingleSignatory(req.singleSignatory());
        p.setStatus(principal.isAdminOrAbove() ? ImmoOfferStatus.ACTIVE : ImmoOfferStatus.PENDING);
        p.setExpiresAt(Instant.now().plus(Duration.ofDays(15)));

        PropertyEntity saved = repository.save(p);
        outboxPublisher.publishOfferProjection("OfferCreated", toProjection(saved));
        return ImmoDtos.PropertyResponse.from(saved, true);
    }

    @Transactional(readOnly = true)
    public List<ImmoDtos.PropertyResponse> search(
            ImmoCategory category,
            String city,
            String neighborhood,
            LandTitleStatus titleStatus,
            Long maxPrice,
            int page,
            int size
    ) {
        Specification<PropertyEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(root.get("status").in(PUBLIC_STATUSES));
            if (category != null) list.add(cb.equal(root.get("category"), category));
            if (city != null && !city.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (neighborhood != null && !neighborhood.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("neighborhood")), neighborhood.trim().toLowerCase(Locale.ROOT)));
            }
            if (titleStatus != null) list.add(cb.equal(root.get("titleStatus"), titleStatus));
            if (maxPrice != null) list.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), maxPrice));
            return cb.and(list.toArray(Predicate[]::new));
        };

        return repository.findAll(spec, PageRequest.of(Math.min(Math.max(page, 0), 1000), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "updatedAt")))
                .stream()
                .map(e -> ImmoDtos.PropertyResponse.from(e, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public ImmoDtos.PropertyResponse getByRefCode(String refCode, AuthenticatedUser principal) {
        PropertyEntity entity = repository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "IMMO_NOT_FOUND", "Bien immobilier introuvable"));
        boolean privilegedView = OfferCodeUtils.canSeeCommission(principal, entity.getOwnerUserId());
        if (!PUBLIC_STATUSES.contains(entity.getStatus()) && !privilegedView) {
            throw new DomainException(HttpStatus.NOT_FOUND, "IMMO_NOT_FOUND", "Bien immobilier introuvable");
        }
        return ImmoDtos.PropertyResponse.from(entity, privilegedView);
    }

    @Transactional
    public ImmoDtos.PropertyResponse updateStatus(UUID id, AuthenticatedUser principal, ImmoOfferStatus target) {
        PropertyEntity entity = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "IMMO_NOT_FOUND", "Bien immobilier introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, entity.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            ImmoOfferStatus cur = entity.getStatus();
            if (cur == ImmoOfferStatus.PENDING || cur == ImmoOfferStatus.REJECTED
                    || cur == ImmoOfferStatus.EXPIRED || cur == ImmoOfferStatus.SOLD) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_REQUIRED", "Transition interdite sans validation admin");
            }
            boolean allowedPartnerTarget = (cur == ImmoOfferStatus.ACTIVE && (target == ImmoOfferStatus.RESERVED || target == ImmoOfferStatus.SOLD))
                    || (cur == ImmoOfferStatus.RESERVED && (target == ImmoOfferStatus.ACTIVE || target == ImmoOfferStatus.SOLD));
            if (!allowedPartnerTarget) {
                throw new DomainException(HttpStatus.FORBIDDEN, "INVALID_PARTNER_TRANSITION", "Transition non autorisée pour un partenaire");
            }
        }

        entity.setStatus(target);
        if (target == ImmoOfferStatus.ACTIVE) {
            entity.setExpiresAt(Instant.now().plus(Duration.ofDays(15)));
        }
        PropertyEntity saved = repository.save(entity);
        outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(saved));
        return ImmoDtos.PropertyResponse.from(saved, true);
    }

    @Override
    public String domainName() {
        return "IMMO";
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerUserId(UUID entityId) {
        return repository.findById(entityId).map(PropertyEntity::getOwnerUserId);
    }

    @Override
    @Transactional
    public int expireStale(Instant cutoff) {
        List<PropertyEntity> stale = repository.findByStatusAndExpiresAtBefore(ImmoOfferStatus.ACTIVE, cutoff);
        for (PropertyEntity prop : stale) {
            prop.setStatus(ImmoOfferStatus.EXPIRED);
            PropertyEntity saved = repository.save(prop);
            outboxPublisher.publishOfferProjection("OfferExpired", toProjection(saved));
        }
        return stale.size();
    }

    private OfferFeedProjectionEvent toProjection(PropertyEntity e) {
        return new OfferFeedProjectionEvent(
                e.getId(),
                "IMMO",
                e.getRefCode(),
                OfferCodeUtils.buildSlug(e.getTitle(), e.getRefCode()),
                e.getOwnerUserId(),
                e.getTitle(),
                OfferCodeUtils.summarize(e.getDescription(), e.getTitle()),
                e.getPriceFcfa(),
                e.getCity(),
                e.getNeighborhood(),
                null,
                e.getStatus().name(),
                e.getExpiresAt()
        );
    }
}
