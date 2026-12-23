package cm.nzountou.global.modules.auto;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.ExpirableOfferService;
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
public class AutoService implements OfferOwnershipProvider, ExpirableOfferService, ModerationOfferProvider {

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
    public AutoDtos.VehicleResponse update(UUID id, AuthenticatedUser principal, AutoDtos.UpdateVehicleRequest req) {
        VehicleEntity entity = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "AUTO_NOT_FOUND", "Véhicule introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, entity.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (entity.getStatus() == AutoOfferStatus.SOLD || entity.getStatus() == AutoOfferStatus.REJECTED) {
                throw new DomainException(HttpStatus.CONFLICT, "OFFER_IMMUTABLE_STATE", "Ce véhicule ne peut plus être modifié");
            }
            if (entity.getStatus() == AutoOfferStatus.ACTIVE || entity.getStatus() == AutoOfferStatus.RESERVED) {
                entity.setStatus(AutoOfferStatus.PENDING);
            }
        }
        if (req.category() != null) entity.setCategory(req.category());
        if (req.title() != null && !req.title().isBlank()) entity.setTitle(req.title().trim());
        if (req.description() != null && !req.description().isBlank()) entity.setDescription(req.description().trim());
        if (req.brand() != null && !req.brand().isBlank()) entity.setBrand(req.brand().trim());
        if (req.model() != null && !req.model().isBlank()) entity.setModel(req.model().trim());
        if (req.modelYear() != null) entity.setModelYear(req.modelYear());
        if (req.horsepowerCv() != null) entity.setHorsepowerCv(req.horsepowerCv());
        if (req.transmission() != null) entity.setTransmission(req.transmission());
        if (req.steering() != null) entity.setSteering(req.steering());
        if (req.engineUnopened() != null) entity.setEngineUnopened(req.engineUnopened());
        if (req.neverUsedAsTaxi() != null) entity.setNeverUsedAsTaxi(req.neverUsedAsTaxi());
        if (req.city() != null && !req.city().isBlank()) entity.setCity(req.city().trim());
        if (req.priceFcfa() != null) entity.setPriceFcfa(req.priceFcfa());
        if (req.commissionFcfa() != null) entity.setCommissionFcfa(req.commissionFcfa());

        VehicleEntity saved = repository.save(entity);
        outboxPublisher.publishOfferProjection("OfferUpdated", toProjection(saved));
        return AutoDtos.VehicleResponse.from(saved, true);
    }

    @Transactional
    public void delete(UUID id, AuthenticatedUser principal) {
        VehicleEntity entity = repository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "AUTO_NOT_FOUND", "Véhicule introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, entity.getOwnerUserId());
        outboxPublisher.publishOfferProjection("OfferDeleted", new OfferFeedProjectionEvent(
                entity.getId(), "AUTO", entity.getRefCode(), OfferCodeUtils.buildSlug(entity.getTitle(), entity.getRefCode()),
                entity.getOwnerUserId(), entity.getTitle(), OfferCodeUtils.summarize(entity.getDescription(), entity.getTitle()),
                entity.getPriceFcfa(), entity.getCity(), null, null, "DELETED", entity.getExpiresAt()
        ));
        repository.delete(entity);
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
    @Transactional(readOnly = true)
    public List<ModerationOfferSummary> findByStatus(String status, int limit) {
        AutoOfferStatus parsed;
        try {
            parsed = AutoOfferStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
        int capped = Math.min(Math.max(limit, 1), 100);
        return repository.findAll(
                        (root, query, cb) -> cb.equal(root.get("status"), parsed),
                        PageRequest.of(0, capped, Sort.by(Sort.Direction.DESC, "updatedAt"))
                )
                .stream()
                .map(e -> new ModerationOfferSummary(
                        e.getId(), "AUTO", e.getRefCode(), e.getOwnerUserId(),
                        e.getTitle(), e.getCity(), e.getPriceFcfa(), e.getStatus().name(), e.getUpdatedAt()
                ))
                .toList();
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
