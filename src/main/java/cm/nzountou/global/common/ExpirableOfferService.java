package cm.nzountou.global.common;

import java.time.Instant;

/**
 * Contrat de fraîcheur J+15 implémenté par les pôles soumis à expiration automatique (IMMO, AUTO).
 */
public interface ExpirableOfferService {

    int expireStale(Instant cutoff);
}
