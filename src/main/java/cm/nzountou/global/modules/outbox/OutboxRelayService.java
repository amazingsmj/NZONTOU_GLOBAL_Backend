package cm.nzountou.global.modules.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.UUID;

/**
 * Relai Outbox vers Redis Streams (P0/P1/P2) déclenché {@code AFTER_COMMIT}
 * et complété par une reprise périodique sans verrouillage global de lot.
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);

    private final OutboxEventRepository repository;
    private final OutboxSingleDispatcher singleDispatcher;

    public OutboxRelayService(OutboxEventRepository repository, OutboxSingleDispatcher singleDispatcher) {
        this.repository = repository;
        this.singleDispatcher = singleDispatcher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOutboxPersisted(OutboxPersistedEvent event) {
        dispatchSafely(event.outboxId());
    }

    @Scheduled(fixedDelayString = "${nzountou.outbox.poll-ms:5000}")
    public int relayPendingEvents() {
        List<OutboxEventEntity> pending = repository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        int publishedCount = 0;
        for (OutboxEventEntity event : pending) {
            if (dispatchSafely(event.getId())) {
                publishedCount++;
            }
        }
        return publishedCount;
    }

    public boolean dispatchSafely(UUID outboxId) {
        try {
            return singleDispatcher.dispatchInNewTx(outboxId);
        } catch (RuntimeException ex) {
            log.error("Erreur irrécupérable lors du traitement Outbox id={} : {}", outboxId, ex.getMessage());
            singleDispatcher.markFailedInNewTx(outboxId, ex.getMessage());
            return false;
        }
    }

    public String resolveStreamKey(String aggregateDomain) {
        return singleDispatcher.resolveStreamKey(aggregateDomain);
    }
}
