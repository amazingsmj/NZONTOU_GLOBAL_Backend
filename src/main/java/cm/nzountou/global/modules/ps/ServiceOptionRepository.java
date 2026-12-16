package cm.nzountou.global.modules.ps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ServiceOptionRepository extends JpaRepository<ServiceOptionEntity, UUID> {
    List<ServiceOptionEntity> findByPackageIdOrderByMandatoryDescLabelAsc(UUID packageId);
}
