package cm.nzountou.global.modules.events;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EventOfferRepository extends JpaRepository<EventOfferEntity, UUID>, JpaSpecificationExecutor<EventOfferEntity> {

    Optional<EventOfferEntity> findByRefCodeIgnoreCase(String refCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EventOfferEntity e WHERE UPPER(e.refCode) = UPPER(:refCode)")
    Optional<EventOfferEntity> findByRefCodeForUpdate(@Param("refCode") String refCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EventOfferEntity e WHERE e.id = :id")
    Optional<EventOfferEntity> findByIdForUpdate(@Param("id") UUID id);
}
