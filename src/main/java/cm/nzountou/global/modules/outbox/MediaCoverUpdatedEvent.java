package cm.nzountou.global.modules.outbox;

import java.util.UUID;

/**
 * Événement propagé via l'Outbox lorsqu'un média de couverture est validé {@code CLEAN} ou révoqué {@code INFECTED}.
 */
public record MediaCoverUpdatedEvent(
        UUID entityId,
        String coverUrl
) {}
