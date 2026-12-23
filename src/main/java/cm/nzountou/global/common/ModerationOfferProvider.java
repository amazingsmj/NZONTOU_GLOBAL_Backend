package cm.nzountou.global.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ModerationOfferProvider {

    record ModerationOfferSummary(
            UUID id,
            String pillar,
            String refCode,
            UUID ownerUserId,
            String title,
            String city,
            Long priceFcfa,
            String status,
            Instant updatedAt
    ) {}

    String domainName();

    List<ModerationOfferSummary> findByStatus(String status, int limit);
}
