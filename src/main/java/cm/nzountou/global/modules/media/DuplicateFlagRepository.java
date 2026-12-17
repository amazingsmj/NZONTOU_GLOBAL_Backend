package cm.nzountou.global.modules.media;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DuplicateFlagRepository extends JpaRepository<DuplicateFlagEntity, UUID> {
    List<DuplicateFlagEntity> findByResolvedAtIsNull();
    boolean existsByDomainAndSourceEntityIdAndSuspectEntityId(ServiceDomain domain, UUID sourceEntityId, UUID suspectEntityId);
}
