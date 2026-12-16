package cm.nzountou.global.modules.ps;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ServicePackageRepository extends JpaRepository<ServicePackageEntity, UUID>, JpaSpecificationExecutor<ServicePackageEntity> {
    Optional<ServicePackageEntity> findByRefCodeIgnoreCase(String refCode);
}
