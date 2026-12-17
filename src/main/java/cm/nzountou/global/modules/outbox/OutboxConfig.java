package cm.nzountou.global.modules.outbox;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class OutboxConfig {

    @Bean
    public OutboxStreamPublisher outboxStreamPublisher(ObjectProvider<StringRedisTemplate> redisProvider, Environment env) {
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            return new RedisOutboxStreamPublisher(redis);
        }
        if (!env.acceptsProfiles(Profiles.of("dev | test"))) {
            throw new IllegalStateException("StringRedisTemplate requis hors profil dev/test pour OutboxStreamPublisher");
        }
        return new InMemoryOutboxStreamPublisher();
    }
}
