package cm.nzountou.global.modules.iam;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {
    Optional<UserEntity> findByPhoneE164(String phoneE164);
    List<UserEntity> findAllByFullNameIgnoreCase(String fullName);
    boolean existsByPhoneE164(String phoneE164);
}
