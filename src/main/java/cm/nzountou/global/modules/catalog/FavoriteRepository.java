package cm.nzountou.global.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FavoriteRepository extends JpaRepository<FavoriteEntity, FavoriteId> {
    List<FavoriteEntity> findAllByIdUserId(UUID userId);
}
