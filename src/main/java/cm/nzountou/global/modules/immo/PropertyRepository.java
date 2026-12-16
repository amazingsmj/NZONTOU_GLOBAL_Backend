package cm.nzountou.global.modules.immo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyRepository extends JpaRepository<PropertyEntity, UUID>, JpaSpecificationExecutor<PropertyEntity> {
    Optional<PropertyEntity> findByRefCodeIgnoreCase(String refCode);
    List<PropertyEntity> findByStatusAndExpiresAtBefore(ImmoOfferStatus status, Instant cutoff);
}
