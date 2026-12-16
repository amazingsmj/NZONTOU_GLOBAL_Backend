package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.DomainException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryLoginSecurityGuard implements LoginSecurityGuard {

    private static final int MAX_FAILURES = 5;
    private static final long LOCK_WINDOW_SEC = 900L;

    private static final class FailureBucket {
        int count;
        Instant expiresAt;
    }

    private final Map<String, FailureBucket> failures = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastTotpStep = new ConcurrentHashMap<>();

    @Override
    public synchronized void checkNotLocked(String key) {
        Instant now = Instant.now();
        failures.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt));
        FailureBucket b = failures.get(key);
        if (b != null && b.count >= MAX_FAILURES) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "LOGIN_RATE_LIMITED", "Trop de tentatives échouées. Réessayez plus tard.");
        }
    }

    @Override
    public synchronized void recordFailure(String key) {
        Instant now = Instant.now();
        FailureBucket b = failures.get(key);
        if (b == null || now.isAfter(b.expiresAt)) {
            b = new FailureBucket();
            b.count = 1;
            b.expiresAt = now.plusSeconds(LOCK_WINDOW_SEC);
            failures.put(key, b);
        } else {
            b.count++;
        }
    }

    @Override
    public synchronized void clearFailures(String key) {
        failures.remove(key);
    }

    @Override
    public synchronized boolean claimTotpStep(UUID userId, long step) {
        if (lastTotpStep.size() > 10_000) {
            lastTotpStep.clear();
        }
        Long prev = lastTotpStep.get(userId);
        if (prev != null && step <= prev) {
            return false;
        }
        lastTotpStep.put(userId, step);
        return true;
    }

    @Override
    public synchronized void checkRateLimit(String key, int maxAttempts, long windowSeconds) {
        Instant now = Instant.now();
        failures.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt));
        FailureBucket b = failures.get(key);
        if (b == null || now.isAfter(b.expiresAt)) {
            b = new FailureBucket();
            b.count = 1;
            b.expiresAt = now.plusSeconds(windowSeconds);
            failures.put(key, b);
            return;
        }
        if (b.count >= maxAttempts) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Trop de requêtes. Réessayez plus tard.");
        }
        b.count++;
    }
}
