package cm.nzountou.global.modules.media;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MediaAssetRepository extends JpaRepository<MediaAssetEntity, UUID> {

    List<MediaAssetEntity> findByDomainAndEntityIdOrderBySortOrderAsc(ServiceDomain domain, UUID entityId);

    List<MediaAssetEntity> findByDomainAndEntityIdAndVisibilityAndScanStatusOrderBySortOrderAsc(
            ServiceDomain domain,
            UUID entityId,
            VisibilityLevel visibility,
            ScanStatus scanStatus
    );

    List<MediaAssetEntity> findByPerceptualHashAndEntityIdNot(String perceptualHash, UUID entityId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE MediaAssetEntity m SET m.cover = false WHERE m.domain = :domain AND m.entityId = :entityId AND m.cover = true")
    int clearExistingCover(@Param("domain") ServiceDomain domain, @Param("entityId") UUID entityId);
}
