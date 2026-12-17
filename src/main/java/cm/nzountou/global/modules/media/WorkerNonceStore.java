package cm.nzountou.global.modules.media;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public interface WorkerNonceStore {
    boolean claimNonce(String nonce);
}

@Configuration
class WorkerNonceConfig {

    private static final Duration NONCE_TTL = Duration.ofSeconds(310);

    @Bean
    public WorkerNonceStore workerNonceStore(ObjectProvider<StringRedisTemplate> redisProvider, Environment env) {
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            return nonce -> Boolean.TRUE.equals(
                    redis.opsForValue().setIfAbsent("webhook:worker:nonce:" + nonce, "1", NONCE_TTL)
            );
        }
        if (!env.acceptsProfiles(Profiles.of("dev | test"))) {
            throw new IllegalStateException("StringRedisTemplate requis hors profil dev/test pour WorkerNonceStore");
        }
        final Map<String, Instant> seen = new ConcurrentHashMap<>();
        return nonce -> {
            Instant now = Instant.now();
            seen.entrySet().removeIf(e -> now.isAfter(e.getValue()));
            return seen.putIfAbsent(nonce, now.plus(NONCE_TTL)) == null;
        };
    }
}
