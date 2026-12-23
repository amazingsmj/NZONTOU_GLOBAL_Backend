package cm.nzountou.global.modules.feed;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class RetentionAndLeadService {

    private static final EnumSet<ItemStatus> OPEN_STATUSES = EnumSet.of(ItemStatus.ACTIVE, ItemStatus.RESERVED);

    private final FavoriteRepository favoriteRepository;
    private final AlertRepository alertRepository;
    private final ContactLeadRepository leadRepository;
    private final FeedItemRepository feedItemRepository;

    public RetentionAndLeadService(
            FavoriteRepository favoriteRepository,
            AlertRepository alertRepository,
            ContactLeadRepository leadRepository,
            FeedItemRepository feedItemRepository
    ) {
        this.favoriteRepository = favoriteRepository;
        this.alertRepository = alertRepository;
        this.leadRepository = leadRepository;
        this.feedItemRepository = feedItemRepository;
    }

    @Transactional
    public FeedDtos.FavoriteResponse addFavorite(UUID userId, UUID feedItemId) {
        FeedItemEntity item = feedItemRepository.findById(feedItemId)
                .filter(f -> OPEN_STATUSES.contains(f.getStatus()))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Offre introuvable ou non disponible"));

        FavoriteId favId = new FavoriteId(userId, feedItemId);
        FavoriteEntity fav = favoriteRepository.findById(favId).orElseGet(() -> {
            FavoriteEntity created = new FavoriteEntity();
            created.setId(favId);
            created.setSavedPriceFcfa(item.getPriceFcfa());
            return favoriteRepository.save(created);
        });
        return toFavoriteResponse(fav, item);
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.FavoriteResponse> listFavorites(UUID userId) {
        return favoriteRepository.findByIdUserId(userId).stream()
                .map(fav -> {
                    FeedItemEntity item = feedItemRepository.findById(fav.getId().getFeedItemId()).orElse(null);
                    if (item == null) return null;
                    return toFavoriteResponse(fav, item);
                })
                .filter(r -> r != null)
                .toList();
    }

    @Transactional
    public void removeFavorite(UUID userId, UUID feedItemId) {
        favoriteRepository.deleteById(new FavoriteId(userId, feedItemId));
    }

    @Transactional
    public FeedDtos.AlertResponse createAlert(UUID userId, FeedDtos.AlertRequest req) {
        AlertEntity alert = new AlertEntity();
        alert.setUserId(userId);
        alert.setPillar(req.pillar());
        alert.setCity(req.city());
        alert.setMaxPriceFcfa(req.maxPriceFcfa());
        alert.setKeyword(req.keyword());
        alert.setChannel(req.channel() != null ? req.channel() : AlertChannel.WHATSAPP);
        alert.setActive(true);
        return FeedDtos.AlertResponse.from(alertRepository.save(alert));
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.AlertResponse> listAlerts(UUID userId) {
        return alertRepository.findByUserId(userId).stream()
                .map(FeedDtos.AlertResponse::from)
                .toList();
    }

    @Transactional
    public FeedDtos.AlertResponse toggleAlert(UUID userId, UUID alertId, boolean active) {
        AlertEntity alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "Alerte introuvable"));
        if (!alert.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous ne pouvez pas modifier cette alerte");
        }
        alert.setActive(active);
        return FeedDtos.AlertResponse.from(alertRepository.save(alert));
    }

    @Transactional(readOnly = true)
    public FeedDtos.AlertMatchesResponse getAlertMatches(UUID userId, UUID alertId) {
        AlertEntity alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "Alerte introuvable"));
        if (!alert.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous ne pouvez pas consulter cette alerte");
        }
        return matchAlert(alert);
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.AlertMatchesResponse> listAllAlertMatches(UUID userId) {
        return alertRepository.findByUserId(userId).stream()
                .filter(AlertEntity::isActive)
                .map(this::matchAlert)
                .toList();
    }

    private FeedDtos.AlertMatchesResponse matchAlert(AlertEntity alert) {
        Specification<FeedItemEntity> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            list.add(cb.equal(root.get("status"), ItemStatus.ACTIVE));
            if (alert.getPillar() != null) {
                list.add(cb.equal(root.get("pillar"), alert.getPillar()));
            }
            if (alert.getCity() != null && !alert.getCity().isBlank()) {
                list.add(cb.equal(cb.lower(root.get("city")), alert.getCity().trim().toLowerCase(Locale.ROOT)));
            }
            if (alert.getMaxPriceFcfa() != null) {
                list.add(cb.lessThanOrEqualTo(root.get("priceFcfa"), alert.getMaxPriceFcfa()));
            }
            if (alert.getKeyword() != null && !alert.getKeyword().isBlank()) {
                String pattern = "%" + alert.getKeyword().trim().toLowerCase(Locale.ROOT) + "%";
                list.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("summary")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("neighborhood"), "")), pattern)
                ));
            }
            return cb.and(list.toArray(Predicate[]::new));
        };
        List<FeedDtos.FeedItemResponse> items = feedItemRepository
                .findAll(spec, PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "publishedAt")))
                .stream()
                .map(FeedDtos.FeedItemResponse::from)
                .toList();
        return new FeedDtos.AlertMatchesResponse(
                alert.getId(), alert.getPillar(), alert.getCity(), alert.getMaxPriceFcfa(),
                alert.getKeyword(), items.size(), items
        );
    }

    @Transactional
    public void deleteAlert(UUID userId, UUID alertId) {
        AlertEntity alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "Alerte introuvable"));
        if (!alert.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous ne pouvez pas supprimer cette alerte");
        }
        alertRepository.delete(alert);
    }

    @Transactional
    public FeedDtos.ContactLeadResponse createLead(AuthenticatedUser principal, FeedDtos.CreateLeadRequest req) {
        FeedItemEntity item = feedItemRepository.findById(req.feedItemId())
                .filter(f -> OPEN_STATUSES.contains(f.getStatus()))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "FEED_ITEM_NOT_FOUND", "Offre introuvable ou indisponible"));

        ContactLeadEntity lead = new ContactLeadEntity();
        lead.setFeedItemId(item.getId());
        lead.setBuyerUserId(principal.id());
        lead.setPartnerUserId(item.getOwnerUserId());
        lead.setBuyerPhone(req.buyerPhone() != null && !req.buyerPhone().isBlank() ? req.buyerPhone().trim() : principal.phoneE164());
        lead.setNotes(req.notes());
        lead.setStage(ContactStage.PROSPECT);
        return FeedDtos.ContactLeadResponse.from(leadRepository.save(lead));
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.ContactLeadResponse> listLeads(AuthenticatedUser principal) {
        List<ContactLeadEntity> rows = principal.isAdminOrAbove()
                ? leadRepository.findAllByOrderByUpdatedAtDesc()
                : leadRepository.findByPartnerUserIdOrderByUpdatedAtDesc(principal.id());
        return rows.stream().map(FeedDtos.ContactLeadResponse::from).toList();
    }

    @Transactional
    public FeedDtos.ContactLeadResponse updateLeadStage(AuthenticatedUser principal, UUID leadId, FeedDtos.UpdateLeadStageRequest req) {
        ContactLeadEntity lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LEAD_NOT_FOUND", "Contact introuvable"));
        if (!principal.isAdminOrAbove() && !lead.getPartnerUserId().equals(principal.id())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Seul le partenaire propriétaire ou un admin peut mettre à jour ce lead");
        }
        lead.setStage(req.stage());
        if (req.notes() != null) {
            lead.setNotes(req.notes());
        }
        return FeedDtos.ContactLeadResponse.from(leadRepository.save(lead));
    }

    private FeedDtos.FavoriteResponse toFavoriteResponse(FavoriteEntity fav, FeedItemEntity item) {
        Long savedPrice = fav.getSavedPriceFcfa();
        Long curPrice = item.getPriceFcfa();
        boolean dropped = savedPrice != null && curPrice != null && curPrice < savedPrice;
        Long delta = (savedPrice != null && curPrice != null) ? (savedPrice - curPrice) : null;
        return new FeedDtos.FavoriteResponse(
                item.getId(), item.getRefCode(), item.getPillar(), item.getTitle(),
                savedPrice, curPrice, dropped, delta, item.getStatus()
        );
    }
}
