package cm.nzountou.global.modules.outbox;

import cm.nzountou.global.config.NzountouProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Exécuteur transactionnel isolé ({@code REQUIRES_NEW}) d'un événement Outbox unitaire
 * avec verrou pessimiste inter-instances, préservation de l'ordre par agrégat et isolation des poison-pills.
 */
@Service
public class OutboxSingleDispatcher {

    private static final Logger log = LoggerFactory.getLogger(OutboxSingleDispatcher.class);

    private final OutboxEventRepository repository;
    private final OutboxStreamPublisher streamPublisher;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final NzountouProperties properties;

    public OutboxSingleDispatcher(
            OutboxEventRepository repository,
            OutboxStreamPublisher streamPublisher,
            ApplicationEventPublisher eventPublisher,
            ObjectMapper objectMapper,
            NzountouProperties properties
    ) {
        this.repository = repository;
        this.streamPublisher = streamPublisher;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean dispatchInNewTx(UUID outboxId) {
        OutboxEventEntity event = repository.findByIdForUpdate(outboxId).orElse(null);
        if (event == null || event.getStatus() != OutboxStatus.PENDING) {
            return false;
        }
        // Préserver l'ordre strict par agrégat : ne pas traiter E2 si un E1 antérieur est encore PENDING
        if (repository.existsByAggregateIdAndStatusAndCreatedAtBefore(
                event.getAggregateId(), OutboxStatus.PENDING, event.getCreatedAt())) {
            return false;
        }

        String streamKey = resolveStreamKey(event.getAggregateDomain());
        try {
            streamPublisher.publish(streamKey, event);
        } catch (RuntimeException ex) {
            log.warn("Echec publication Outbox id={} sur stream={}, reste PENDING pour reprise : {}",
                    event.getId(), streamKey, ex.getMessage());
            return false;
        }

        // Ne pas écraser la projection locale si un événement plus récent a déjà été publié
        boolean superseded = repository.existsByAggregateIdAndStatusAndCreatedAtAfter(
                event.getAggregateId(), OutboxStatus.PUBLISHED, event.getCreatedAt());
        if (!superseded) {
            publishLocalProjectionEvent(event);
        }

        event.setStatus(OutboxStatus.PUBLISHED);
        event.setPublishedAt(Instant.now());
        repository.save(event);
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailedInNewTx(UUID outboxId, String reason) {
        repository.findByIdForUpdate(outboxId).ifPresent(event -> {
            if (event.getStatus() == OutboxStatus.PENDING) {
                event.setStatus(OutboxStatus.FAILED);
                repository.save(event);
                log.error("Evénement Outbox id={} passé en FAILED (poison-pill) : {}", outboxId, reason);
            }
        });
    }

    public String resolveStreamKey(String aggregateDomain) {
        if (aggregateDomain == null) {
            return properties.getOutbox().getStreamP1();
        }
        return switch (aggregateDomain.trim().toUpperCase(Locale.ROOT)) {
            case "EVENTS" -> properties.getOutbox().getStreamP0();
            case "MEDIA" -> properties.getOutbox().getStreamP2();
            default -> properties.getOutbox().getStreamP1();
        };
    }

    private void publishLocalProjectionEvent(OutboxEventEntity event) {
        try {
            if ("MediaScanRequested".equals(event.getEventType())) {
                return;
            }
            if ("MediaCoverUpdated".equals(event.getEventType())) {
                MediaCoverUpdatedEvent coverEvt = objectMapper.readValue(event.getPayloadJson(), MediaCoverUpdatedEvent.class);
                eventPublisher.publishEvent(coverEvt);
            } else {
                OfferFeedProjectionEvent projection = objectMapper.readValue(event.getPayloadJson(), OfferFeedProjectionEvent.class);
                eventPublisher.publishEvent(new OutboxDispatchedEvent(event.getId(), projection));
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erreur désérialisation payload Outbox id=" + event.getId(), e);
        }
    }
}
