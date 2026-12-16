package cm.nzountou.global.modules.feed;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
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

    public FeedService(FeedItemRepository feedItemRepository, ContactLeadRepository leadRepository) {
        this.feedItemRepository = feedItemRepository;
        this.leadRepository = leadRepository;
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
        int clampedPage = Math.max(page, 0);

        Specification<FeedItemEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("status").in(includeClosed ? ALL_FEED_STATUSES : OPEN_STATUSES));

            if (pillar != null) {
                predicates.add(cb.equal(root.get("pillar"), pillar));
            }
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (neighborhood != null && !neighborhood.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("neighborhood")),
                        "%" + escapeLike(neighborhood.trim().toLowerCase(Locale.ROOT)) + "%", '\\'));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), maxPrice));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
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
    public int recordWaClick(String refCode) {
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
            AuthenticatedUser principal
    ) {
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

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
