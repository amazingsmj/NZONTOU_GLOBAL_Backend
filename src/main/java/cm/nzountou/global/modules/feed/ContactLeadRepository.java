package cm.nzountou.global.modules.feed;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContactLeadRepository extends JpaRepository<ContactLeadEntity, UUID> {
    List<ContactLeadEntity> findByPartnerUserIdOrderByUpdatedAtDesc(UUID partnerUserId);
    List<ContactLeadEntity> findAllByOrderByUpdatedAtDesc();
}
