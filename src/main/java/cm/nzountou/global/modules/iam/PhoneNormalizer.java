package cm.nzountou.global.modules.iam;

/**
 * Normalise les numéros locaux camerounais (ex. 655190279) et internationaux vers le format E.164.
 */
public final class PhoneNormalizer {

    private PhoneNormalizer() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim().replaceAll("[\\s\\-\\.\\(\\)]+", "");
        if (cleaned.matches("^[26][0-9]{8}$")) {
            return "+237" + cleaned;
        }
        if (cleaned.matches("^237[26][0-9]{8}$")) {
            return "+" + cleaned;
        }
        if (cleaned.matches("^00[1-9][0-9]{6,14}$")) {
            return "+" + cleaned.substring(2);
        }
        return cleaned;
    }
}
