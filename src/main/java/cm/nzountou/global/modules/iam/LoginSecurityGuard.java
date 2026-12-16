package cm.nzountou.global.modules.iam;

import java.util.UUID;

public interface LoginSecurityGuard {
    void checkNotLocked(String key);
    void recordFailure(String key);
    void clearFailures(String key);
    boolean claimTotpStep(UUID userId, long step);
    void checkRateLimit(String key, int maxAttempts, long windowSeconds);
}
