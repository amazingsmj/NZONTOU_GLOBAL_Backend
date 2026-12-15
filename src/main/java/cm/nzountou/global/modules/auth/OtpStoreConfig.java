package cm.nzountou.global.modules.auth;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Sélection déterministe d'OtpStore et LoginGuard sans piège d'ordre d'auto-configuration @ConditionalOnBean.
 * Échoue au démarrage (fail-closed) en profil prod-ovh si Redis est absent.
 */
@Configuration
public class OtpStoreConfig {

    @Bean
    public OtpStore otpStore(ObjectProvider<StringRedisTemplate> redisProvider, Environment env) {
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            return new RedisOtpStore(redis);
        }
        if (env.acceptsProfiles(Profiles.of("prod-ovh & !test"))) {
            throw new IllegalStateException("StringRedisTemplate requis en production (prod-ovh) pour OtpStore");
        }
        return new InMemoryOtpStore();
    }

    @Bean
    public LoginSecurityGuard loginSecurityGuard(ObjectProvider<StringRedisTemplate> redisProvider, Environment env) {
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            return new RedisLoginSecurityGuard(redis);
        }
        if (env.acceptsProfiles(Profiles.of("prod-ovh & !test"))) {
            throw new IllegalStateException("StringRedisTemplate requis en production (prod-ovh) pour LoginSecurityGuard");
        }
        return new InMemoryLoginSecurityGuard();
    }
}
