package cm.nzountou.global.modules.outbox;

import java.time.Instant;
import java.util.UUID;

/**
 * Événement métier neutre émis par les 5 pôles vers {@code feed_db.feed_items}.
 * Ne transporte jamais de commission secrète ({@code commissionFcfa}).
 */
public record OfferFeedProjectionEvent(
        UUID offerId,
        String pillar,
        String refCode,
        String slug,
        UUID ownerUserId,
        String title,
        String summary,
        Long priceFcfa,
        String city,
        String neighborhood,
        String coverUrl,
        String status,
        Instant expiresAt
) {}
