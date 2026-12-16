package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.DomainException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

public class RedisLoginSecurityGuard implements LoginSecurityGuard {

    private static final int MAX_FAILURES = 5;
    private static final String LOCK_WINDOW_SEC = "900";
    private static final String TOTP_STEP_TTL_SEC = "120";

    private static final DefaultRedisScript<Long> INCR_TTL_SCRIPT = new DefaultRedisScript<>(
            """
            local c = redis.call('INCR', KEYS[1])
            if c == 1 or redis.call('TTL', KEYS[1]) == -1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return c
            """,
            Long.class
    );

    private static final DefaultRedisScript<Long> CLAIM_TOTP_SCRIPT = new DefaultRedisScript<>(
            """
            local prev = redis.call('GET', KEYS[1])
            local cur = tonumber(ARGV[1])
            if prev and cur <= tonumber(prev) then
                return 0
            end
            redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[2])
            return 1
            """,
            Long.class
    );

    private final StringRedisTemplate redis;

    public RedisLoginSecurityGuard(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void checkNotLocked(String key) {
        String val = redis.opsForValue().get("login:fail:" + key);
        if (val != null && Integer.parseInt(val) >= MAX_FAILURES) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "LOGIN_RATE_LIMITED", "Trop de tentatives échouées. Réessayez plus tard.");
        }
    }

    @Override
    public void recordFailure(String key) {
        redis.execute(INCR_TTL_SCRIPT, List.of("login:fail:" + key), LOCK_WINDOW_SEC);
    }

    @Override
    public void clearFailures(String key) {
        redis.delete("login:fail:" + key);
    }

    @Override
    public boolean claimTotpStep(UUID userId, long step) {
        Long ok = redis.execute(CLAIM_TOTP_SCRIPT, List.of("totp:last:" + userId), String.valueOf(step), TOTP_STEP_TTL_SEC);
        return ok != null && ok == 1L;
    }

    @Override
    public void checkRateLimit(String key, int maxAttempts, long windowSeconds) {
        Long count = redis.execute(INCR_TTL_SCRIPT, List.of("rl:" + key), String.valueOf(windowSeconds));
        if (count != null && count > maxAttempts) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Trop de requêtes. Réessayez plus tard.");
        }
    }
}
