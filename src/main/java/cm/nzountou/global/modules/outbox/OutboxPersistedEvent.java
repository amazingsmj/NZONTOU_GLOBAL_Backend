package cm.nzountou.global.modules.outbox;

import java.util.UUID;

/**
 * Signal interne émis après persistance d'un événement Outbox pour déclenchement {@code AFTER_COMMIT}.
 */
public record OutboxPersistedEvent(UUID outboxId) {}
