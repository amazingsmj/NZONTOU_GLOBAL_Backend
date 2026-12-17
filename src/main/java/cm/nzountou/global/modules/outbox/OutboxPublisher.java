package cm.nzountou.global.modules.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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
        eventPublisher.publishEvent(new OutboxPersistedEvent(saved.getId()));
    }

    @Transactional
    public void publishMediaCoverUpdate(UUID entityId, String coverUrl) {
        OutboxEventEntity outbox = new OutboxEventEntity();
        outbox.setAggregateDomain("MEDIA");
        outbox.setAggregateId(entityId);
        outbox.setEventType("MediaCoverUpdated");
        outbox.setPayloadJson(toJson(new MediaCoverUpdatedEvent(entityId, coverUrl)));
        outbox.setStatus(OutboxStatus.PENDING);
        OutboxEventEntity saved = repository.save(outbox);
        eventPublisher.publishEvent(new OutboxPersistedEvent(saved.getId()));
    }

    @Transactional
    public void publishMediaScanRequest(
            UUID assetId,
            String domain,
            UUID entityId,
            String kind,
            String visibility,
            String storageKey,
            boolean cover
    ) {
        OutboxEventEntity outbox = new OutboxEventEntity();
        outbox.setAggregateDomain("MEDIA");
        outbox.setAggregateId(assetId);
        outbox.setEventType("MediaScanRequested");
        outbox.setPayloadJson(toJson(new MediaScanRequestedPayload(assetId, domain, entityId, kind, visibility, storageKey, cover)));
        outbox.setStatus(OutboxStatus.PENDING);
        OutboxEventEntity saved = repository.save(outbox);
        eventPublisher.publishEvent(new OutboxPersistedEvent(saved.getId()));
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erreur sérialisation payload Outbox", e);
        }
    }
}
