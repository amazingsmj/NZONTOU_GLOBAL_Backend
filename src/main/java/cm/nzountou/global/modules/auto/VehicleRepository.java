package cm.nzountou.global.modules.auto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<VehicleEntity, UUID>, JpaSpecificationExecutor<VehicleEntity> {
    Optional<VehicleEntity> findByRefCodeIgnoreCase(String refCode);
    List<VehicleEntity> findByStatusAndExpiresAtBefore(AutoOfferStatus status, Instant cutoff);
}
