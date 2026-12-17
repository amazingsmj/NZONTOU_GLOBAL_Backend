package cm.nzountou.global.modules.outbox;

import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implémentation production publiant les événements Outbox dans Redis Streams avec bornage approximatif ({@code MAXLEN ~ 10000}).
 */
public class RedisOutboxStreamPublisher implements OutboxStreamPublisher {

    private static final long MAX_STREAM_LENGTH = 10_000L;

    private final StringRedisTemplate redis;

    public RedisOutboxStreamPublisher(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void publish(String streamKey, OutboxEventEntity event) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", event.getId().toString());
        fields.put("domain", event.getAggregateDomain());
        fields.put("aggregateId", event.getAggregateId().toString());
        fields.put("eventType", event.getEventType());
        fields.put("payloadJson", event.getPayloadJson());
        redis.opsForStream().add(StreamRecords.string(fields).withStreamKey(streamKey));
        redis.opsForStream().trim(streamKey, MAX_STREAM_LENGTH, true);
    }
}
