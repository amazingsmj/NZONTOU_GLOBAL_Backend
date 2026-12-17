package cm.nzountou.global.modules.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    List<OutboxEventEntity> findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OutboxEventEntity o WHERE o.id = :id")
    Optional<OutboxEventEntity> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByAggregateIdAndStatusAndCreatedAtBefore(UUID aggregateId, OutboxStatus status, Instant createdAt);

    boolean existsByAggregateIdAndStatusAndCreatedAtAfter(UUID aggregateId, OutboxStatus status, Instant createdAt);
}
