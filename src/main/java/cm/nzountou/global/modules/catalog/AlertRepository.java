package cm.nzountou.global.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<AlertEntity, UUID> {
    List<AlertEntity> findAllByUserId(UUID userId);
}
