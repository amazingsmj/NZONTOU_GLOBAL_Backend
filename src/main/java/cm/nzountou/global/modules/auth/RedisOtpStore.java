package cm.nzountou.global.modules.auth;

import cm.nzountou.global.common.DomainException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Implémentation production Redis/Valkey via scripts Lua atomiques :
 * - Zéro race TOCTOU (anti-replay OTP, plafond 5 essais strict, TTL atomique sur rate-limit).
 */
public class RedisOtpStore implements OtpStore {

    private static final int MAX_REQUESTS_PER_WINDOW = 3;
    private static final String RATE_WINDOW_SEC = "900";
    private static final String OTP_TTL_SEC = "300";
    private static final String MAX_ATTEMPTS = "5";

    private static final DefaultRedisScript<Long> STORE_OTP_SCRIPT = new DefaultRedisScript<>(
            """
            local rl = redis.call('INCR', KEYS[1])
            if rl == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[2])
            elseif redis.call('TTL', KEYS[1]) == -1 then
                redis.call('EXPIRE', KEYS[1], ARGV[2])
            end
            if rl > tonumber(ARGV[1]) then
                return 0
            end
            redis.call('SET', KEYS[2], ARGV[3], 'EX', ARGV[4])
            redis.call('DEL', KEYS[3])
            return 1
            """,
            Long.class
    );

    private static final DefaultRedisScript<Long> VERIFY_OTP_SCRIPT = new DefaultRedisScript<>(
            """
            local stored = redis.call('GET', KEYS[1])
            if not stored then
                return 0
            end
            if stored == ARGV[1] then
                redis.call('DEL', KEYS[1], KEYS[2])
                return 1
            end
            local att = redis.call('INCR', KEYS[2])
            if att == 1 or redis.call('TTL', KEYS[2]) == -1 then
                redis.call('EXPIRE', KEYS[2], ARGV[2])
            end
            if att >= tonumber(ARGV[3]) then
                redis.call('DEL', KEYS[1], KEYS[2])
            end
            return 0
            """,
            Long.class
    );

    private final StringRedisTemplate redis;

    public RedisOtpStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void storeOtpHash(String phoneE164, String otpHash) {
        Long ok = redis.execute(
                STORE_OTP_SCRIPT,
                List.of("otp:rl:" + phoneE164, "otp:code:" + phoneE164, "otp:att:" + phoneE164),
                String.valueOf(MAX_REQUESTS_PER_WINDOW), RATE_WINDOW_SEC, otpHash, OTP_TTL_SEC
        );
        if (ok == null || ok == 0L) {
            throw new DomainException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_RATE_LIMITED",
                    "Trop de demandes OTP. Réessayez dans 15 minutes."
            );
        }
    }

    @Override
    public boolean verifyAndConsumeOtp(String phoneE164, String candidateHash) {
        Long ok = redis.execute(
                VERIFY_OTP_SCRIPT,
                List.of("otp:code:" + phoneE164, "otp:att:" + phoneE164),
                candidateHash, OTP_TTL_SEC, MAX_ATTEMPTS
        );
        return ok != null && ok == 1L;
    }
}
