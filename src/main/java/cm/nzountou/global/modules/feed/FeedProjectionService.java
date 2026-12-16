package cm.nzountou.global.modules.feed;

import cm.nzountou.global.modules.outbox.OfferFeedProjectionEvent;
import cm.nzountou.global.modules.outbox.OutboxDispatchedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projection CQRS asynchrone/événementielle dans {@code feed_db.feed_items} depuis les 5 pôles.
 * Remplace le fil WhatsApp tout en garantissant qu'aucune offre PENDING/REJECTED ni commission n'est exposée.
 */
@Service
public class FeedProjectionService {

    private final FeedItemRepository feedItemRepository;

    public FeedProjectionService(FeedItemRepository feedItemRepository) {
        this.feedItemRepository = feedItemRepository;
    }

    @EventListener
    @Transactional
    public void onOutboxDispatched(OutboxDispatchedEvent event) {
        OfferFeedProjectionEvent p = event.projection();
        String st = p.status();
        if ("PENDING".equalsIgnoreCase(st) || "REJECTED".equalsIgnoreCase(st)) {
            feedItemRepository.findById(p.offerId()).ifPresent(feedItemRepository::delete);
            return;
        }

        FeedItemEntity item = feedItemRepository.findById(p.offerId()).orElseGet(() -> {
            FeedItemEntity created = new FeedItemEntity();
            created.setId(p.offerId());
            return created;
        });

        item.setPillar(PillarCode.valueOf(p.pillar()));
        item.setRefCode(p.refCode());
        item.setSlug(p.slug());
        item.setOwnerUserId(p.ownerUserId());
        item.setTitle(p.title());
        item.setSummary(truncateSummary(p.summary()));
        item.setPriceFcfa(p.priceFcfa());
        item.setCity(p.city());
        item.setNeighborhood(p.neighborhood());
        item.setCoverUrl(p.coverUrl());
        item.setStatus(mapStatus(st));
        item.setExpiresAt(p.expiresAt());
        feedItemRepository.save(item);
    }

    private ItemStatus mapStatus(String raw) {
        return switch (raw.toUpperCase()) {
            case "ACTIVE" -> ItemStatus.ACTIVE;
            case "RESERVED", "FULL" -> ItemStatus.RESERVED;
            case "EXPIRED" -> ItemStatus.EXPIRED;
            default -> ItemStatus.SOLD;
        };
    }

    private String truncateSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return "Opportunité vérifiée NZOUNTOU GLOBAL";
        }
        String trimmed = summary.trim();
        return trimmed.length() > 280 ? trimmed.substring(0, 280) : trimmed;
    }
}
