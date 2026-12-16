package cm.nzountou.global.common;

import java.util.Optional;
import java.util.UUID;

/**
 * Contrat léger permettant à {@code modules.media} de vérifier qu'un partenaire
 * possède bien l'offre cible sans créer de dépendance vers les dépôts métier.
 */
public interface OfferOwnershipProvider {

    String domainName();

    Optional<UUID> findOwnerUserId(UUID entityId);
}
