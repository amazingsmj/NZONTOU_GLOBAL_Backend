package cm.nzountou.global.modules.outbox;

import cm.nzountou.global.common.ExpirableOfferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Job de fraîcheur J+15 : expire automatiquement les offres éligibles (IMMO, AUTO)
 * dont la date {@code expires_at} est dépassée et propage la transition vers {@code feed_db}.
 */
@Service
public class FreshnessExpirationService {

    private static final Logger log = LoggerFactory.getLogger(FreshnessExpirationService.class);

    private final List<ExpirableOfferService> expirableServices;

    public FreshnessExpirationService(List<ExpirableOfferService> expirableServices) {
        this.expirableServices = expirableServices;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void runScheduledExpiration() {
        expireAllStale(Instant.now());
    }

    @Transactional
    public int expireAllStale(Instant cutoff) {
        int total = 0;
        for (ExpirableOfferService service : expirableServices) {
            total += service.expireStale(cutoff);
        }
        if (total > 0) {
            log.info("Freshness J+15 expiration completed: {} offers expired", total);
        }
        return total;
    }
}
