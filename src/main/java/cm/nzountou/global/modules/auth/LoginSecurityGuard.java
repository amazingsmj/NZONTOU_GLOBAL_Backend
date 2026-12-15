package cm.nzountou.global.modules.auth;

import java.util.UUID;

public interface LoginSecurityGuard {
    void checkNotLocked(String key);
    void recordFailure(String key);
    void clearFailures(String key);

    /** Empêche la réutilisation du même code/step TOTP (RFC 6238 replay protection). */
    boolean claimTotpStep(UUID userId, long step);
}
