package cm.nzountou.global.modules.ps;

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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PsService implements OfferOwnershipProvider, ModerationOfferProvider {

    private static final EnumSet<PsOfferStatus> PUBLIC_STATUSES = EnumSet.of(
            PsOfferStatus.ACTIVE, PsOfferStatus.PAUSED
    );

    private final ServicePackageRepository packageRepository;
    private final ServiceOptionRepository optionRepository;
    private final OutboxPublisher outboxPublisher;

    public PsService(
            ServicePackageRepository packageRepository,
            ServiceOptionRepository optionRepository,
            OutboxPublisher outboxPublisher
    ) {
        this.packageRepository = packageRepository;
        this.optionRepository = optionRepository;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public PsDtos.ServicePackageResponse create(AuthenticatedUser principal, PsDtos.CreateServicePackageRequest req) {
        ServicePackageEntity pkg = new ServicePackageEntity();
        pkg.setRefCode(OfferCodeUtils.generateRefCode("PSV"));
        pkg.setOwnerUserId(principal.id());
        pkg.setCategory(req.category());
        pkg.setTitle(req.title().trim());
        pkg.setDescription(req.description().trim());
        pkg.setDeliverables(req.deliverables().trim());
        pkg.setBasePriceFcfa(req.basePriceFcfa());
        pkg.setDeliveryDays(req.deliveryDays());
        pkg.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Yaoundé");
        pkg.setStatus(principal.isAdminOrAbove() ? PsOfferStatus.ACTIVE : PsOfferStatus.PENDING);

        ServicePackageEntity saved = packageRepository.save(pkg);
        List<ServiceOptionEntity> savedOptions = new ArrayList<>();
        if (req.options() != null) {
            for (PsDtos.CreateOptionInput optInput : req.options()) {
                ServiceOptionEntity opt = new ServiceOptionEntity();
                opt.setPackageId(saved.getId());
                opt.setLabel(optInput.label().trim());
                opt.setExtraPriceFcfa(optInput.extraPriceFcfa());
                opt.setMandatory(optInput.mandatory());
                savedOptions.add(optionRepository.save(opt));
            }
        }
        outboxPublisher.publishOfferProjection("OfferCreated", toProjection(saved));
        return PsDtos.ServicePackageResponse.from(saved, savedOptions);
    }

    @Transactional(readOnly = true)
    public List<PsDtos.ServicePackageResponse> search(ServiceCategory category, String city, int page, int size) {
        Specification<ServicePackageEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(cb.equal(root.get("status"), PsOfferStatus.ACTIVE));
            if (category != null) list.add(cb.equal(root.get("category"), category));
            if (city != null && !city.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(list.toArray(Predicate[]::new));
        };
        return packageRepository.findAll(spec, PageRequest.of(Math.min(Math.max(page, 0), 1000), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "updatedAt")))
                .stream()
                .map(p -> PsDtos.ServicePackageResponse.from(p, optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PsDtos.ServicePackageResponse getByRefCode(String refCode, AuthenticatedUser principal) {
        ServicePackageEntity pkg = packageRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        boolean privileged = OfferCodeUtils.canSeeCommission(principal, pkg.getOwnerUserId());
        if (!PUBLIC_STATUSES.contains(pkg.getStatus()) && !privileged) {
            throw new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable");
        }
        List<ServiceOptionEntity> options = optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(pkg.getId());
        return PsDtos.ServicePackageResponse.from(pkg, options);
    }

    @Transactional
    public PsDtos.ServicePackageResponse update(UUID id, AuthenticatedUser principal, PsDtos.UpdateServicePackageRequest req) {
        ServicePackageEntity pkg = packageRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, pkg.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (pkg.getStatus() == PsOfferStatus.REJECTED || pkg.getStatus() == PsOfferStatus.ARCHIVED) {
                throw new DomainException(HttpStatus.CONFLICT, "OFFER_IMMUTABLE_STATE", "Ce pack ne peut plus être modifié");
            }
            if (pkg.getStatus() == PsOfferStatus.ACTIVE || pkg.getStatus() == PsOfferStatus.PAUSED) {
                pkg.setStatus(PsOfferStatus.PENDING);
            }
        }
        if (req.category() != null) pkg.setCategory(req.category());
        if (req.title() != null && !req.title().isBlank()) pkg.setTitle(req.title().trim());
        if (req.description() != null && !req.description().isBlank()) pkg.setDescription(req.description().trim());
        if (req.deliverables() != null && !req.deliverables().isBlank()) pkg.setDeliverables(req.deliverables().trim());
        if (req.basePriceFcfa() != null) pkg.setBasePriceFcfa(req.basePriceFcfa());
        if (req.deliveryDays() != null) pkg.setDeliveryDays(req.deliveryDays());
        if (req.city() != null && !req.city().isBlank()) pkg.setCity(req.city().trim());

        ServicePackageEntity saved = packageRepository.save(pkg);
        outboxPublisher.publishOfferProjection("OfferUpdated", toProjection(saved));
        return PsDtos.ServicePackageResponse.from(saved, optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(saved.getId()));
    }

    @Transactional
    public void deleteOption(UUID packageId, UUID optionId, AuthenticatedUser principal) {
        ServicePackageEntity pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, pkg.getOwnerUserId());
        ServiceOptionEntity opt = optionRepository.findById(optionId)
                .filter(o -> o.getPackageId().equals(packageId))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "OPTION_NOT_FOUND", "Option introuvable pour ce pack"));
        optionRepository.delete(opt);
    }

    @Transactional
    public void delete(UUID id, AuthenticatedUser principal) {
        ServicePackageEntity pkg = packageRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, pkg.getOwnerUserId());
        outboxPublisher.publishOfferProjection("OfferDeleted", new OfferFeedProjectionEvent(
                pkg.getId(), "PS", pkg.getRefCode(), OfferCodeUtils.buildSlug(pkg.getTitle(), pkg.getRefCode()),
                pkg.getOwnerUserId(), pkg.getTitle(), OfferCodeUtils.summarize(pkg.getDescription(), pkg.getTitle()),
                pkg.getBasePriceFcfa(), pkg.getCity(), null, null, "DELETED", Instant.now()
        ));
        optionRepository.deleteAll(optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(id));
        packageRepository.delete(pkg);
    }

    @Transactional
    public PsDtos.ServicePackageResponse updateStatus(UUID id, AuthenticatedUser principal, PsOfferStatus target) {
        ServicePackageEntity pkg = packageRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, pkg.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            PsOfferStatus cur = pkg.getStatus();
            if (cur == PsOfferStatus.PENDING || cur == PsOfferStatus.REJECTED || cur == PsOfferStatus.ARCHIVED) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_REQUIRED", "Transition interdite sans validation admin");
            }
            boolean allowedPartnerTarget = (cur == PsOfferStatus.ACTIVE && (target == PsOfferStatus.PAUSED || target == PsOfferStatus.ARCHIVED))
                    || (cur == PsOfferStatus.PAUSED && (target == PsOfferStatus.ACTIVE || target == PsOfferStatus.ARCHIVED));
            if (!allowedPartnerTarget) {
                throw new DomainException(HttpStatus.FORBIDDEN, "INVALID_PARTNER_TRANSITION", "Transition non autorisée");
            }
        }
        pkg.setStatus(target);
        ServicePackageEntity saved = packageRepository.save(pkg);
        outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(saved));
        return PsDtos.ServicePackageResponse.from(saved, optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(saved.getId()));
    }

    @Transactional
    public PsDtos.ServiceOptionResponse addOption(UUID packageId, AuthenticatedUser principal, PsDtos.CreateOptionInput req) {
        ServicePackageEntity pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, pkg.getOwnerUserId());

        if (!principal.isAdminOrAbove()) {
            if (pkg.getStatus() == PsOfferStatus.REJECTED || pkg.getStatus() == PsOfferStatus.ARCHIVED) {
                throw new DomainException(HttpStatus.CONFLICT, "PS_IMMUTABLE_STATE", "Ce pack ne peut plus être modifié");
            }
            if (pkg.getStatus() == PsOfferStatus.ACTIVE || pkg.getStatus() == PsOfferStatus.PAUSED) {
                // La modification d'options tarifaires par un partenaire repasse le pack en modération
                pkg.setStatus(PsOfferStatus.PENDING);
                ServicePackageEntity updated = packageRepository.save(pkg);
                outboxPublisher.publishOfferProjection("OfferStatusChanged", toProjection(updated));
            }
        }

        ServiceOptionEntity opt = new ServiceOptionEntity();
        opt.setPackageId(pkg.getId());
        opt.setLabel(req.label().trim());
        opt.setExtraPriceFcfa(req.extraPriceFcfa());
        opt.setMandatory(req.mandatory());
        return PsDtos.ServiceOptionResponse.from(optionRepository.save(opt));
    }

    @Override
    public String domainName() {
        return "PS";
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwnerUserId(UUID entityId) {
        return packageRepository.findById(entityId).map(ServicePackageEntity::getOwnerUserId);
    }

    @Transactional(readOnly = true)
    public PsDtos.QuoteResponse calculateQuote(String refCode, PsDtos.CalculateQuoteRequest req) {
        ServicePackageEntity pkg = packageRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PS_NOT_FOUND", "Pack de service introuvable"));
        if (pkg.getStatus() != PsOfferStatus.ACTIVE) {
            throw new DomainException(HttpStatus.CONFLICT, "PS_UNAVAILABLE", "Ce pack n'est pas actif pour le moment");
        }
        List<ServiceOptionEntity> allOptions = optionRepository.findByPackageIdOrderByMandatoryDescLabelAsc(pkg.getId());
        Map<UUID, ServiceOptionEntity> byId = allOptions.stream()
                .collect(Collectors.toMap(ServiceOptionEntity::getId, Function.identity()));

        Set<UUID> selectedIds = new LinkedHashSet<>();
        for (ServiceOptionEntity opt : allOptions) {
            if (opt.isMandatory()) {
                selectedIds.add(opt.getId());
            }
        }
        if (req != null && req.optionIds() != null) {
            for (UUID requestedId : req.optionIds()) {
                if (!byId.containsKey(requestedId)) {
                    throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_OPTION", "Option invalide pour ce pack : " + requestedId);
                }
                selectedIds.add(requestedId);
            }
        }

        long basePrice = pkg.getBasePriceFcfa() != null ? pkg.getBasePriceFcfa() : 0L;
        long total = basePrice;
        List<PsDtos.ServiceOptionResponse> included = new ArrayList<>();
        for (UUID optId : selectedIds) {
            ServiceOptionEntity opt = byId.get(optId);
            total = Math.addExact(total, opt.getExtraPriceFcfa());
            included.add(PsDtos.ServiceOptionResponse.from(opt));
        }

        return new PsDtos.QuoteResponse(
                pkg.getRefCode(),
                pkg.getTitle(),
                basePrice,
                included,
                total,
                pkg.getDeliveryDays()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModerationOfferSummary> findByStatus(String status, int limit) {
        PsOfferStatus parsed;
        try {
            parsed = PsOfferStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
        int capped = Math.min(Math.max(limit, 1), 100);
        return packageRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("status"), parsed),
                        PageRequest.of(0, capped, Sort.by(Sort.Direction.DESC, "updatedAt"))
                )
                .stream()
                .map(e -> new ModerationOfferSummary(
                        e.getId(), "PS", e.getRefCode(), e.getOwnerUserId(),
                        e.getTitle(), e.getCity(), e.getBasePriceFcfa(), e.getStatus().name(), e.getUpdatedAt()
                ))
                .toList();
    }

    private OfferFeedProjectionEvent toProjection(ServicePackageEntity p) {
        return new OfferFeedProjectionEvent(
                p.getId(),
                "PS",
                p.getRefCode(),
                OfferCodeUtils.buildSlug(p.getTitle(), p.getRefCode()),
                p.getOwnerUserId(),
                p.getTitle(),
                OfferCodeUtils.summarize(p.getDescription(), p.getTitle()),
                p.getBasePriceFcfa(),
                p.getCity(),
                null,
                null,
                p.getStatus().name(),
                Instant.now().plus(Duration.ofDays(30))
        );
    }
}
