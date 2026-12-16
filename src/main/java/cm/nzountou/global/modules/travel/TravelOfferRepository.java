package cm.nzountou.global.modules.travel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface TravelOfferRepository extends JpaRepository<TravelOfferEntity, UUID>, JpaSpecificationExecutor<TravelOfferEntity> {
    Optional<TravelOfferEntity> findByRefCodeIgnoreCase(String refCode);
}
