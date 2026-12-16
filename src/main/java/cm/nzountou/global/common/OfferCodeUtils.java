package cm.nzountou.global.common;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import cm.nzountou.global.modules.iam.UserRole;
import org.springframework.http.HttpStatus;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/**
 * Utilitaires communs aux 5 pôles métiers (références uniques, slugs SEO, résumés et contrôle BOLA).
 */
public final class OfferCodeUtils {

    private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private OfferCodeUtils() {
    }

    public static String generateRefCode(String pillarPrefix) {
        StringBuilder sb = new StringBuilder(pillarPrefix.length() + 9);
        sb.append("NG-").append(pillarPrefix).append('-');
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }

    public static String buildSlug(String title, String refCode) {
        String norm = Normalizer.normalize(title == null ? "" : title, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (norm.length() > 140) {
            norm = norm.substring(0, 140).replaceAll("-+$", "");
        }
        String suffix = refCode.toLowerCase(Locale.ROOT);
        return norm.isEmpty() ? suffix : norm + "-" + suffix;
    }

    public static String summarize(String text, String fallbackTitle) {
        String raw = (text != null && !text.isBlank()) ? text.trim() : (fallbackTitle != null ? fallbackTitle.trim() : "Offre NZOUNTOU GLOBAL");
        return raw.length() > 260 ? raw.substring(0, 260) : raw;
    }

    public static boolean canSeeCommission(AuthenticatedUser principal, UUID ownerUserId) {
        if (principal == null || principal.role() == UserRole.BUYER) {
            return false;
        }
        return principal.isAdminOrAbove() || principal.id().equals(ownerUserId);
    }

    public static void assertCanModifyOffer(AuthenticatedUser principal, UUID ownerUserId) {
        if (principal == null) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentification requise");
        }
        if (!principal.isAdminOrAbove() && !principal.id().equals(ownerUserId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous n'êtes pas propriétaire de cette offre");
        }
    }
}
