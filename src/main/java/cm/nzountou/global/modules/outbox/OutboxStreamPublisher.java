package cm.nzountou.global.modules.outbox;

/**
 * Contrat de publication des événements Outbox vers le broker Redis Streams ({@code P0}/{@code P1}/{@code P2}).
 */
public interface OutboxStreamPublisher {

    void publish(String streamKey, OutboxEventEntity event);
}
