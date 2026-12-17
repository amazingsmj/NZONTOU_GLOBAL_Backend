package cm.nzountou.global.modules.auto;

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
public class AutoService implements OfferOwnershipProvider, ExpirableOfferService {

    private static final EnumSet<AutoOfferStatus> PUBLIC_STATUSES = EnumSet.of(
            AutoOfferStatus.ACTIVE, AutoOfferStatus.RESERVED, AutoOfferStatus.SOLD
    );

    private final VehicleRepository repository;
    private final OutboxPublisher outboxPublisher;

    public AutoService(VehicleRepository repository, OutboxPublisher outboxPublisher) {
        this.repository = repository;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public AutoDtos.VehicleResponse create(AuthenticatedUser principal, AutoDtos.CreateVehicleRequest req) {
        VehicleEntity v = new VehicleEntity();
        v.setRefCode(OfferCodeUtils.generateRefCode("AUTO"));
        v.setOwnerUserId(principal.id());
        v.setCategory(req.category());
        v.setTitle(req.title().trim());
        v.setDescription(req.description().trim());
        v.setBrand(req.brand().trim());
        v.setModel(req.model().trim());
        v.setModelYear(req.modelYear());
        v.setHorsepowerCv(req.horsepowerCv());
        v.setTransmission(req.transmission());
        v.setSteering(req.steering());
        v.setEngineUnopened(req.engineUnopened());
        v.setNeverUsedAsTaxi(req.neverUsedAsTaxi());
        v.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Yaoundé");
        v.setPriceFcfa(req.priceFcfa());
        v.setCommissionFcfa(req.commissionFcfa() != null ? req.commissionFcfa() : 0L);
        v.setStatus(principal.isAdminOrAbove() ? AutoOfferStatus.ACTIVE : AutoOfferStatus.PENDING);
        v.setExpiresAt(Instant.now().plus(Duration.ofDays(15)));

        VehicleEntity saved = repository.save(v);
        outboxPublisher.publishOfferProjection("OfferCreated", toProjection(saved));
        return AutoDtos.VehicleResponse.from(saved, true);
    }

    @Transactional(readOnly = true)
    public List<AutoDtos.VehicleResponse> search(
            AutoCategory category,
            String brand,
            SteeringSide steering,
            String city,
            Long maxPrice,
            int page,
            int size
    ) {
        Specification<VehicleEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(root.get("status").in(PUBLIC_STATUSES));
            if (category != null) list.add(cb.equal(root.get("category"), category));
            if (brand != null && !brand.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase(Locale.ROOT)));
            }
            if (steering != null) list.add(cb.equal(root.get("steering"), steering));
            if (city != null && !city.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (maxPrice != null) list.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), maxPrice));
            return cb.and(list.toArray(Predicate[]::new));
        };

        return repository.findAll(spec, PageRequest.of(Math.min(Math.max(page, 0), 1000), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "updatedAt")))
                .stream()
                .map(e -> AutoDtos.VehicleResponse.from(e, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public AutoDtos.VehicleResponse getByRefCode(String refCode, AuthenticatedUser principal) {
        VehicleEntity entity = repository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "AUTO_NOT_FOUND", "Véhicule introuvable"));
        boolean privilegedView = OfferCodeUtils.canSeeCommission(principal, entity.getOwnerUserId());
        if (!PUBLIC_STATUSES.contains(entity.getStatus()) && !privilegedView) {
            throw new DomainException(HttpStatus.NOT_FOUND, "AUTO_NOT_FOUND", "Véhicule introuvable");
        }
        return AutoDtos.VehicleResponse.from(entity, privilegedView);
    }

    @Transactional
    public AutoDtos.VehicleResponse updateStatus(UUID id, AuthenticatedUser principal, AutoOfferStatus target) {
        VehicleEntity entity = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "AUTO_NOT_FOUND", "Véhicule introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, entity.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            AutoOfferStatus cur = entity.getStatus();
            if (cur == AutoOfferStatus.PENDING || cur == AutoOfferStatus.REJECTED
                    || cur == AutoOfferStatus.EXPIRED || cur == AutoOfferStatus.SOLD) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_REQUIRED", "Transition interdite sans validation admin");
            }
            boolean allowedPartnerTarget = (cur == AutoOfferStatus.ACTIVE && (target == AutoOfferStatus.RESERVED || target == AutoOfferStatus.SOLD))
                    || (cur == AutoOfferStatus.RESERVED && (target == AutoOfferStatus.ACTIVE || target == AutoOfferStatus.SOLD));
            if (!allowedPartnerTarget) {
                throw new DomainException(HttpStatus.FORBIDDEN, "INVALID_PARTNER_TRANSITION", "Transition non autorisée pour un partenaire");
            }
        }

        entity.setStatus(target);
        if (target == AutoOfferStatus.ACTIVE) {
            entity.setExpiresAt(Instant.now().plus(Duration.ofDays(15)));
        }
        VehicleEntity saved = repository.save(entity);
        outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(saved));
        return AutoDtos.VehicleResponse.from(saved, true);
    }

    @Override
    public String domainName() {
        return "AUTO";
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerUserId(UUID entityId) {
        return repository.findById(entityId).map(VehicleEntity::getOwnerUserId);
    }

    @Override
    @Transactional
    public int expireStale(Instant cutoff) {
        List<VehicleEntity> stale = repository.findByStatusAndExpiresAtBefore(AutoOfferStatus.ACTIVE, cutoff);
        for (VehicleEntity v : stale) {
            v.setStatus(AutoOfferStatus.EXPIRED);
            VehicleEntity saved = repository.save(v);
            outboxPublisher.publishOfferProjection("OfferExpired", toProjection(saved));
        }
        return stale.size();
    }

    private OfferFeedProjectionEvent toProjection(VehicleEntity e) {
        return new OfferFeedProjectionEvent(
                e.getId(),
                "AUTO",
                e.getRefCode(),
                OfferCodeUtils.buildSlug(e.getTitle(), e.getRefCode()),
                e.getOwnerUserId(),
                e.getTitle(),
                OfferCodeUtils.summarize(e.getDescription(), e.getTitle()),
                e.getPriceFcfa(),
                e.getCity(),
                null,
                null,
                e.getStatus().name(),
                e.getExpiresAt()
        );
    }
}
