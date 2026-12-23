package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.config.NzountouProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;

@Service
public class TotpService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int PERIOD_SECONDS = 30;
    private static final int DIGITS = 6;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String encryptionSecret;

    public TotpService(NzountouProperties properties) {
        this.encryptionSecret = properties.getSecurity().getTotpEncryptionSecret();
    }

    public String generateBase32Secret() {
        byte[] bytes = new byte[20];
        secureRandom.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    public String encryptSecret(String base32Secret) {
        return CryptoUtils.encryptAesGcm(encryptionSecret, base32Secret);
    }

    public String decryptSecret(String encryptedSecret) {
        return CryptoUtils.decryptAesGcm(encryptionSecret, encryptedSecret);
    }

    public String generateCurrentCode(String base32Secret) {
        return generateCodeAtStep(base32Secret, Instant.now().getEpochSecond() / PERIOD_SECONDS);
    }

    public static final long ENROLLMENT_TTL_SECONDS = 600L;

    public String buildOtpAuthUri(String phoneE164, String base32Secret) {
        String issuer = URLEncoder.encode("NZOUNTOU GLOBAL", StandardCharsets.UTF_8);
        String label = URLEncoder.encode("NZOUNTOU GLOBAL:" + phoneE164, StandardCharsets.UTF_8);
        return "otpauth://totp/" + label + "?secret=" + base32Secret + "&issuer=" + issuer
                + "&digits=" + DIGITS + "&period=" + PERIOD_SECONDS;
    }

    public String createEnrollmentToken(UUID userId, String base32Secret) {
        long expiresAt = Instant.now().getEpochSecond() + ENROLLMENT_TTL_SECONDS;
        return CryptoUtils.encryptAesGcm(encryptionSecret, userId + "|" + expiresAt + "|" + base32Secret);
    }

    public String parseEnrollmentToken(String setupToken, UUID expectedUserId) {
        String payload;
        try {
            payload = CryptoUtils.decryptAesGcm(encryptionSecret, setupToken);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Jeton d'enrôlement 2FA invalide", ex);
        }
        String[] parts = payload.split("\\|", 3);
        if (parts.length != 3 || !parts[0].equals(expectedUserId.toString())) {
            throw new IllegalArgumentException("Jeton d'enrôlement 2FA invalide");
        }
        long expiresAt = Long.parseLong(parts[1]);
        if (Instant.now().getEpochSecond() > expiresAt) {
            throw new IllegalArgumentException("Jeton d'enrôlement 2FA expiré");
        }
        return parts[2];
    }

    public OptionalLong verifyBase32AndGetStep(String base32Secret, String code) {
        if (base32Secret == null || base32Secret.isBlank() || code == null || !code.matches("^\\d{6}$")) {
            return OptionalLong.empty();
        }
        long currentStep = Instant.now().getEpochSecond() / PERIOD_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            long candidateStep = currentStep + offset;
            if (CryptoUtils.constantTimeEquals(generateCodeAtStep(base32Secret, candidateStep), code)) {
                return OptionalLong.of(candidateStep);
            }
        }
        return OptionalLong.empty();
    }

    public OptionalLong verifyEncryptedAndGetStep(String encryptedSecret, String code) {
        if (encryptedSecret == null || code == null || !code.matches("^\\d{6}$")) {
            return OptionalLong.empty();
        }
        String base32Secret;
        try {
            base32Secret = decryptSecret(encryptedSecret);
        } catch (IllegalStateException e) {
            return OptionalLong.empty();
        }
        return verifyBase32AndGetStep(base32Secret, code);
    }

    private String generateCodeAtStep(String base32Secret, long step) {
        try {
            byte[] key = decodeBase32(base32Secret);
            byte[] data = ByteBuffer.allocate(8).putLong(step).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Erreur calcul TOTP", e);
        }
    }

    private static String encodeBase32(byte[] data) {
        StringBuilder sb = new StringBuilder((data.length * 8 + 4) / 5);
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                sb.append(BASE32_ALPHABET.charAt((buffer >> (bitsLeft - 5)) & 0x1F));
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) {
            sb.append(BASE32_ALPHABET.charAt((buffer << (5 - bitsLeft)) & 0x1F));
        }
        return sb.toString();
    }

    private static byte[] decodeBase32(String secret) {
        String clean = secret.replace("=", "").replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        byte[] out = new byte[(clean.length() * 5) / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int idx = 0;
        for (int i = 0; i < clean.length(); i++) {
            int val = BASE32_ALPHABET.indexOf(clean.charAt(i));
            if (val < 0) throw new IllegalArgumentException("Secret Base32 invalide");
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[idx++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return Arrays.copyOf(out, idx);
    }
}
