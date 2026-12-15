package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.domain.enums.AlertChannel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
public class AlertService {

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Transactional
    public CatalogDtos.AlertResponse create(UUID userId, CatalogDtos.CreateAlertRequest req) {
        AlertEntity alert = new AlertEntity();
        alert.setUserId(userId);
        alert.setPillar(req.pillar());
        alert.setCriteriaJson(req.criteriaJson() != null ? new HashMap<>(req.criteriaJson()) : new HashMap<>());
        alert.setChannel(req.channel() != null ? req.channel() : AlertChannel.BOTH);
        alert.setActive(true);
        return CatalogDtos.AlertResponse.from(alertRepository.save(alert));
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.AlertResponse> list(UUID userId) {
        return alertRepository.findAllByUserId(userId).stream()
                .map(CatalogDtos.AlertResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID userId, UUID alertId) {
        AlertEntity alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "Alerte introuvable"));
        if (!alert.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "BOLA_FORBIDDEN", "Vous ne pouvez supprimer que vos propres alertes");
        }
        alertRepository.delete(alert);
    }
}
