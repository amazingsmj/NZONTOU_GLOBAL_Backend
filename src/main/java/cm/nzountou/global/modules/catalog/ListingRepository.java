package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.domain.enums.ListingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<ListingEntity, UUID>, JpaSpecificationExecutor<ListingEntity> {

    Optional<ListingEntity> findByRefCodeIgnoreCase(String refCode);

    Optional<ListingEntity> findBySlug(String slug);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ListingEntity l SET l.waClicks = l.waClicks + 1 WHERE UPPER(l.refCode) = UPPER(:refCode) AND l.status IN :statuses")
    int incrementWaClicks(@Param("refCode") String refCode, @Param("statuses") Collection<ListingStatus> statuses);
}
