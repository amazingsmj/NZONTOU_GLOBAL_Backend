package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.domain.enums.ListingStatus;
import cm.nzountou.global.domain.enums.PillarCode;
import cm.nzountou.global.domain.enums.UserRole;
import cm.nzountou.global.modules.auth.AuthenticatedUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ListingService {

    static final List<ListingStatus> PUBLIC_STATUSES = List.of(
            ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.SOLD
    );

    private final ListingRepository listingRepository;

    public ListingService(ListingRepository listingRepository) {
        this.listingRepository = listingRepository;
    }

    @Transactional
    public CatalogDtos.ListingDetailResponse create(CatalogDtos.CreateListingRequest req, AuthenticatedUser actor) {
        if (actor.role() == UserRole.BUYER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "LISTING_CREATE_FORBIDDEN", "Seuls les partenaires et admins peuvent publier");
        }

        ListingEntity entity = new ListingEntity();
        String shortSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        String refCode = "NG-" + req.pillar().name() + "-" + shortSuffix;

        entity.setRefCode(refCode);
        entity.setSlug(buildSlug(req.pillar(), req.title(), shortSuffix));
        entity.setOwnerId(actor.id());
        entity.setPillar(req.pillar());
        entity.setSubtype(req.subtype().trim());
        entity.setTitle(req.title().trim());
        entity.setDescription(req.description() != null ? req.description().trim() : "");
        entity.setPriceFcfa(req.priceFcfa());
        entity.setCommissionFcfa(req.commissionFcfa() != null ? req.commissionFcfa() : 0L);
        entity.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Yaoundé");
        entity.setNeighborhood(req.neighborhood() != null ? req.neighborhood().trim() : "");
        entity.setStockTotal(req.stockTotal());
        entity.setStockRemaining(req.stockTotal());
        entity.setAttributesJson(req.attributesJson() != null ? new HashMap<>(req.attributesJson()) : new HashMap<>());
        // PARTNER toujours modéré (PENDING) ; ADMIN/SUPER_ADMIN publié directement (ACTIVE)
        entity.setStatus(actor.isAdminOrAbove() ? ListingStatus.ACTIVE : ListingStatus.PENDING);

        ListingEntity saved = listingRepository.save(entity);
        return CatalogDtos.ListingDetailResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public CatalogDtos.PublicListingPageResponse searchPublic(
            PillarCode pillar,
            String city,
            String neighborhood,
            Long minPrice,
            Long maxPrice,
            String q,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        Specification<ListingEntity> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            preds.add(root.get("status").in(PUBLIC_STATUSES));

            if (pillar != null) {
                preds.add(cb.equal(root.get("pillar"), pillar));
            }
            if (city != null && !city.isBlank()) {
                preds.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (neighborhood != null && !neighborhood.isBlank()) {
                String nbPattern = "%" + escapeLike(neighborhood.trim().toLowerCase(Locale.ROOT)) + "%";
                preds.add(cb.like(cb.lower(root.get("neighborhood")), nbPattern, '\\'));
            }
            if (minPrice != null) {
                preds.add(cb.greaterThanOrEqualTo(root.get("priceFcfa"), minPrice));
            }
            if (maxPrice != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), maxPrice));
            }
            if (q != null && !q.isBlank()) {
                String boundedQ = q.trim();
                if (boundedQ.length() > 100) {
                    boundedQ = boundedQ.substring(0, 100);
                }
                String pattern = "%" + escapeLike(boundedQ.toLowerCase(Locale.ROOT)) + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\'),
                        cb.like(cb.lower(root.get("neighborhood")), pattern, '\\'),
                        cb.like(cb.lower(root.get("refCode")), pattern, '\\')
                ));
            }
            return cb.and(preds.toArray(Predicate[]::new));
        };

        Page<ListingEntity> res = listingRepository.findAll(
                spec,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return new CatalogDtos.PublicListingPageResponse(
                res.getContent().stream().map(CatalogDtos.PublicListingResponse::from).toList(),
                res.getTotalElements(),
                safePage,
                safeSize
        );
    }

    @Transactional(readOnly = true)
    public CatalogDtos.PublicListingResponse getPublicByRefOrSlug(String refOrSlug) {
        ListingEntity listing = findByRefOrSlugOrThrow(refOrSlug);
        if (!PUBLIC_STATUSES.contains(listing.getStatus())) {
            throw new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable");
        }
        return CatalogDtos.PublicListingResponse.from(listing);
    }

    @Transactional
    public CatalogDtos.ListingDetailResponse updateStatus(UUID listingId, ListingStatus newStatus, AuthenticatedUser actor) {
        if (actor.role() == UserRole.BUYER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Action non autorisée");
        }
        ListingEntity listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable"));

        if (!actor.isAdminOrAbove()) {
            if (!listing.getOwnerId().equals(actor.id())) {
                throw new DomainException(HttpStatus.FORBIDDEN, "BOLA_FORBIDDEN", "Vous ne pouvez modifier que vos propres annonces");
            }
            ListingStatus current = listing.getStatus();
            if (current == ListingStatus.PENDING || current == ListingStatus.REJECTED) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_ADMIN_ONLY", "L'annonce doit d'abord être validée par un Admin");
            }
            if (newStatus == ListingStatus.REJECTED || newStatus == ListingStatus.PENDING) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_ADMIN_ONLY", "Ce statut est réservé à la modération Admin");
            }
            if (current != ListingStatus.RESERVED && newStatus == ListingStatus.ACTIVE) {
                throw new DomainException(HttpStatus.FORBIDDEN, "MODERATION_ADMIN_ONLY", "La publication initiale est réservée aux Admins");
            }
        }

        listing.setStatus(newStatus);
        if (newStatus == ListingStatus.ACTIVE) {
            listing.setLastConfirmedAt(Instant.now());
        }
        return CatalogDtos.ListingDetailResponse.from(listingRepository.save(listing));
    }

    @Transactional(readOnly = true)
    public CatalogDtos.ShareLinkResponse buildShareLink(String refCode, boolean hideCommission, AuthenticatedUser actor) {
        ListingEntity listing = listingRepository.findByRefCodeIgnoreCase(refCode)
                .filter(l -> PUBLIC_STATUSES.contains(l.getStatus()))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable"));

        boolean canSeeCommission = actor != null
                && actor.role() != UserRole.BUYER
                && (actor.isAdminOrAbove() || listing.getOwnerId().equals(actor.id()));
        boolean effectiveHide = hideCommission || !canSeeCommission;

        String shortUrl = "https://nzountou.cm/r/" + listing.getRefCode();
        String priceLabel = listing.getPriceFcfa() != null
                ? String.format(Locale.FRENCH, "%,d FCFA", listing.getPriceFcfa())
                : "Prix sur demande";

        StringBuilder msg = new StringBuilder()
                .append("[").append(listing.getRefCode()).append("] ")
                .append(listing.getTitle()).append(" — ")
                .append(listing.getCity());
        if (!listing.getNeighborhood().isBlank()) {
            msg.append(" (").append(listing.getNeighborhood()).append(")");
        }
        msg.append("\nPrix : ").append(priceLabel);
        if (!effectiveHide && listing.getCommissionFcfa() > 0) {
            msg.append(String.format(Locale.FRENCH, " (Commission : %,d FCFA)", listing.getCommissionFcfa()));
        }
        msg.append("\nVoir fiche : ").append(shortUrl);

        return new CatalogDtos.ShareLinkResponse(
                listing.getRefCode(),
                shortUrl,
                effectiveHide,
                listing.getTitle() + " • " + priceLabel,
                listing.getPriceFcfa(),
                msg.toString()
        );
    }

    @Transactional
    public CatalogDtos.WaClickResponse trackWaClick(String refCode) {
        int updated = listingRepository.incrementWaClicks(refCode, PUBLIC_STATUSES);
        if (updated == 0) {
            throw new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable");
        }
        ListingEntity listing = listingRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable"));
        return new CatalogDtos.WaClickResponse(listing.getRefCode(), listing.getWaClicks());
    }

    private ListingEntity findByRefOrSlugOrThrow(String refOrSlug) {
        return listingRepository.findByRefCodeIgnoreCase(refOrSlug)
                .or(() -> listingRepository.findBySlug(refOrSlug))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable"));
    }

    private static String escapeLike(String raw) {
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String buildSlug(PillarCode pillar, String title, String suffix) {
        String normalized = Normalizer.normalize(title, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (normalized.length() > 80) {
            normalized = normalized.substring(0, 80).replaceAll("-$", "");
        }
        return pillar.name().toLowerCase(Locale.ROOT) + "-" + normalized + "-" + suffix.toLowerCase(Locale.ROOT);
    }
}
