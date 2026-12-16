package cm.nzountou.global.modules.feed;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface FeedItemRepository extends JpaRepository<FeedItemEntity, UUID>, JpaSpecificationExecutor<FeedItemEntity> {

    Optional<FeedItemEntity> findByRefCodeIgnoreCase(String refCode);

    Optional<FeedItemEntity> findBySlugIgnoreCase(String slug);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE FeedItemEntity f SET f.waClicks = f.waClicks + 1 WHERE UPPER(f.refCode) = UPPER(:refCode) AND f.status IN :allowed")
    int incrementWaClicksIfPublic(@Param("refCode") String refCode, @Param("allowed") Collection<ItemStatus> allowed);
}
