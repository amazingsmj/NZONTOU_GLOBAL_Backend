package cm.nzountou.global.modules.auth;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.common.DomainException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fallback mémoire pour dev/tests sans serveur Redis (avec purge des entrées expirées).
 */
public class InMemoryOtpStore implements OtpStore {

    private static final int MAX_REQUESTS_PER_WINDOW = 3;
    private static final long RATE_WINDOW_SEC = 900L;
    private static final long OTP_TTL_SEC = 300L;
    private static final int MAX_ATTEMPTS = 5;

    private static final class RateWindow {
        int count;
        Instant windowEnd;
    }

    private static final class OtpRecord {
        final String hash;
        final Instant expiresAt;
        int attempts;

        OtpRecord(String hash, Instant expiresAt) {
            this.hash = hash;
            this.expiresAt = expiresAt;
        }
    }

    private final Map<String, RateWindow> rateWindows = new ConcurrentHashMap<>();
    private final Map<String, OtpRecord> otpRecords = new ConcurrentHashMap<>();

    @Override
    public synchronized void storeOtpHash(String phoneE164, String otpHash) {
        Instant now = Instant.now();
        pruneExpired(now);
        RateWindow rw = rateWindows.get(phoneE164);
        if (rw == null || now.isAfter(rw.windowEnd)) {
            rw = new RateWindow();
            rw.count = 1;
            rw.windowEnd = now.plusSeconds(RATE_WINDOW_SEC);
            rateWindows.put(phoneE164, rw);
        } else {
            if (rw.count >= MAX_REQUESTS_PER_WINDOW) {
                throw new DomainException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OTP_RATE_LIMITED",
                        "Trop de demandes OTP. Réessayez dans 15 minutes."
                );
            }
            rw.count++;
        }
        otpRecords.put(phoneE164, new OtpRecord(otpHash, now.plusSeconds(OTP_TTL_SEC)));
    }

    @Override
    public synchronized boolean verifyAndConsumeOtp(String phoneE164, String candidateHash) {
        Instant now = Instant.now();
        OtpRecord rec = otpRecords.get(phoneE164);
        if (rec == null || now.isAfter(rec.expiresAt)) {
            otpRecords.remove(phoneE164);
            return false;
        }
        if (CryptoUtils.constantTimeEquals(rec.hash, candidateHash)) {
            otpRecords.remove(phoneE164);
            return true;
        }
        rec.attempts++;
        if (rec.attempts >= MAX_ATTEMPTS) {
            otpRecords.remove(phoneE164);
        }
        return false;
    }

    private void pruneExpired(Instant now) {
        rateWindows.entrySet().removeIf(e -> now.isAfter(e.getValue().windowEnd));
        otpRecords.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt));
    }
}
