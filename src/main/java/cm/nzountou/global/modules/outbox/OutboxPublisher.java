package cm.nzountou.global.modules.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class OutboxPublisher {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public OutboxPublisher(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void publishOfferProjection(String eventType, OfferFeedProjectionEvent projection) {
        OutboxEventEntity outbox = new OutboxEventEntity();
        outbox.setAggregateDomain(projection.pillar());
        outbox.setAggregateId(projection.offerId());
        outbox.setEventType(eventType);
        outbox.setPayloadJson(toJson(projection));
        outbox.setStatus(OutboxStatus.PENDING);
        OutboxEventEntity saved = repository.save(outbox);

        eventPublisher.publishEvent(new OutboxDispatchedEvent(saved.getId(), projection));
        saved.setStatus(OutboxStatus.PUBLISHED);
        saved.setPublishedAt(Instant.now());
        repository.save(saved);
    }

    private String toJson(OfferFeedProjectionEvent payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erreur sérialisation payload Outbox", e);
        }
    }
}
