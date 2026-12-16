package cm.nzountou.global.modules.outbox;

import java.util.UUID;

public record OutboxDispatchedEvent(
        UUID outboxId,
        OfferFeedProjectionEvent projection
) {}
