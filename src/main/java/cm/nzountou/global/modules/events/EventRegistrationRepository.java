package cm.nzountou.global.modules.events;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRegistrationRepository extends JpaRepository<EventRegistrationEntity, UUID> {
    List<EventRegistrationEntity> findByEventOfferId(UUID eventOfferId);
    Optional<EventRegistrationEntity> findByQrCodeToken(String qrCodeToken);
    boolean existsByEventOfferIdAndAttendeePhoneAndStatusIn(
            UUID eventOfferId,
            String attendeePhone,
            Collection<RegistrationStatus> statuses
    );
}
