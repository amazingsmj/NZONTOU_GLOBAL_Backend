package cm.nzountou.global.modules.feed;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
import cm.nzountou.global.modules.iam.LoginSecurityGuard;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Service
public class FeedService {

    private static final EnumSet<ItemStatus> OPEN_STATUSES = EnumSet.of(ItemStatus.ACTIVE, ItemStatus.RESERVED);
    private static final EnumSet<ItemStatus> ALL_FEED_STATUSES = EnumSet.allOf(ItemStatus.class);

    private final FeedItemRepository feedItemRepository;
    private final ContactLeadRepository leadRepository;
    private final LoginSecurityGuard loginSecurityGuard;

    public FeedService(
            FeedItemRepository feedItemRepository,
            ContactLeadRepository leadRepository,
            LoginSecurityGuard loginSecurityGuard
    ) {
        this.feedItemRepository = feedItemRepository;
        this.leadRepository = leadRepository;
        this.loginSecurityGuard = loginSecurityGuard;
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.FeedItemResponse> searchFeed(
            PillarCode pillar,
            String city,
            String neighborhood,
            Long maxPrice,
            String q,
            boolean includeClosed,
            int page,
            int size
    ) {
        int clampedSize = Math.min(Math.max(size, 1), 50);
        int clampedPage = Math.min(Math.max(page, 0), 1000);
        String boundedCity = boundFilter(city, 60);
        String boundedNeighborhood = boundFilter(neighborhood, 80);
        String boundedQuery = boundFilter(q, 100);

        Specification<FeedItemEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("status").in(includeClosed ? ALL_FEED_STATUSES : OPEN_STATUSES));

            if (pillar != null) {
                predicates.add(cb.equal(root.get("pillar"), pillar));
            }
            if (boundedCity != null) {
                predicates.add(cb.equal(cb.lower(root.get("city")), boundedCity.toLowerCase(Locale.ROOT)));
            }
            if (boundedNeighborhood != null) {
                predicates.add(cb.like(cb.lower(root.get("neighborhood")),
                        "%" + escapeLike(boundedNeighborhood.toLowerCase(Locale.ROOT)) + "%", '\\'));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), maxPrice));
            }
            if (boundedQuery != null) {
                String pattern = "%" + escapeLike(boundedQuery.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("summary")), pattern, '\\'),
                        cb.like(cb.lower(root.get("refCode")), pattern, '\\')
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return feedItemRepository.findAll(spec, PageRequest.of(clampedPage, clampedSize, Sort.by(Sort.Direction.DESC, "publishedAt")))
                .stream()
                .map(FeedDtos.FeedItemResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FeedDtos.FeedItemResponse getByRefOrSlug(String refOrSlug) {
        FeedItemEntity item = feedItemRepository.findByRefCodeIgnoreCase(refOrSlug)
                .or(() -> feedItemRepository.findBySlugIgnoreCase(refOrSlug))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Offre introuvable dans le fil"));
        return FeedDtos.FeedItemResponse.from(item);
    }

    @Transactional
    public int recordWaClick(String refCode, String ipAddress) {
        String safeIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress.trim() : "unknown";
        loginSecurityGuard.checkRateLimit("feed:wa:ip:" + safeIp, 60, 900L);
        int updated = feedItemRepository.incrementWaClicksIfPublic(refCode, OPEN_STATUSES);
        if (updated == 0) {
            throw new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Offre active introuvable");
        }
        return feedItemRepository.findByRefCodeIgnoreCase(refCode)
                .map(FeedItemEntity::getWaClicks)
                .orElse(0);
    }

    @Transactional
    public FeedDtos.ReportUnavailableResponse reportUnavailable(
            String refCode,
            FeedDtos.ReportUnavailableRequest req,
            AuthenticatedUser principal,
            String ipAddress
    ) {
        String safeIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress.trim() : "unknown";
        loginSecurityGuard.checkRateLimit("feed:report:ip:" + safeIp, 10, 900L);
        FeedItemEntity item = feedItemRepository.findByRefCodeIgnoreCase(refCode)
                .filter(f -> OPEN_STATUSES.contains(f.getStatus()))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Offre active introuvable"));

        ContactLeadEntity lead = new ContactLeadEntity();
        lead.setFeedItemId(item.getId());
        lead.setPartnerUserId(item.getOwnerUserId());
        if (principal != null) {
            lead.setBuyerUserId(principal.id());
        }
        if (req != null) {
            lead.setBuyerPhone(req.buyerPhone());
            lead.setNotes(req.notes() != null && !req.notes().isBlank() ? req.notes().trim() : "Signalé comme déjà vendu / indisponible");
        } else {
            lead.setNotes("Signalé comme déjà vendu / indisponible");
        }
        lead.setReportedUnavailable(true);
        lead.setStage(ContactStage.PROSPECT);
        ContactLeadEntity saved = leadRepository.save(lead);

        return new FeedDtos.ReportUnavailableResponse(saved.getId(), item.getRefCode(), true);
    }

    @Transactional(readOnly = true)
    public String resolveRedirectTarget(String refCode) {
        FeedItemEntity item = feedItemRepository.findByRefCodeIgnoreCase(refCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Référence introuvable"));
        String safeSlug = item.getSlug().replaceAll("[^a-zA-Z0-9\\-_]", "");
        return "/catalogue/" + item.getPillar().name().toLowerCase(Locale.ROOT) + "/" + safeSlug;
    }

    private String boundFilter(String value, int maxLen) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
