package cm.nzountou.global.modules.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSessionEntity, UUID> {

    Optional<UserSessionEntity> findByRefreshTokenHash(String refreshTokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM UserSessionEntity s WHERE s.refreshTokenHash = :hash")
    Optional<UserSessionEntity> findByRefreshTokenHashForUpdate(@Param("hash") String refreshTokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE UserSessionEntity s SET s.revokedAt = :now WHERE s.tokenFamilyId = :familyId AND s.revokedAt IS NULL")
    int revokeAllActiveByTokenFamilyId(@Param("familyId") UUID familyId, @Param("now") Instant now);
}
