package cm.nzountou.global.modules.travel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TravelFileRepository extends JpaRepository<TravelFileEntity, UUID> {
    List<TravelFileEntity> findByTravelOfferIdOrderByUpdatedAtDesc(UUID travelOfferId);
}
