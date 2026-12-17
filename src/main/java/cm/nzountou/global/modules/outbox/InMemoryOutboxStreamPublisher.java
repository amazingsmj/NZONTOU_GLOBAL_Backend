package cm.nzountou.global.modules.outbox;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Implémentation en mémoire utilisée hors Redis (profil {@code dev}/{@code test}) et pour les tests de reprise sur panne.
 */
public class InMemoryOutboxStreamPublisher implements OutboxStreamPublisher {

    public record PublishedStreamRecord(
            String streamKey,
            UUID eventId,
            String domain,
            UUID aggregateId,
            String eventType,
            String payloadJson
    ) {}

    private final List<PublishedStreamRecord> records = new CopyOnWriteArrayList<>();
    private final AtomicBoolean failNextPublish = new AtomicBoolean(false);

    @Override
    public void publish(String streamKey, OutboxEventEntity event) {
        if (failNextPublish.compareAndSet(true, false)) {
            throw new IllegalStateException("Simulated stream publisher outage for " + streamKey);
        }
        records.add(new PublishedStreamRecord(
                streamKey,
                event.getId(),
                event.getAggregateDomain(),
                event.getAggregateId(),
                event.getEventType(),
                event.getPayloadJson()
        ));
    }

    public List<PublishedStreamRecord> getRecords() {
        return List.copyOf(records);
    }

    public void clear() {
        records.clear();
        failNextPublish.set(false);
    }

    public void setFailNextPublish(boolean fail) {
        failNextPublish.set(fail);
    }
}
