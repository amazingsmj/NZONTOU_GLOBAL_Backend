package cm.nzountou.global.modules.outbox;

import java.util.UUID;

/**
 * Payload émis sur le stream {@code P2} lors de la confirmation d'upload d'un média vers MinIO Quarantaine.
 */
public record MediaScanRequestedPayload(
        UUID assetId,
        String domain,
        UUID entityId,
        String kind,
        String visibility,
        String storageKey,
        boolean cover
) {}
