package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.common.DomainException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ListingRepository listingRepository;

    public FavoriteService(FavoriteRepository favoriteRepository, ListingRepository listingRepository) {
        this.favoriteRepository = favoriteRepository;
        this.listingRepository = listingRepository;
    }

    @Transactional
    public CatalogDtos.FavoriteResponse add(UUID userId, UUID listingId) {
        ListingEntity listing = listingRepository.findById(listingId)
                .filter(l -> ListingService.PUBLIC_STATUSES.contains(l.getStatus()))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "LISTING_NOT_FOUND", "Annonce introuvable"));

        FavoriteId favId = new FavoriteId(userId, listingId);
        FavoriteEntity fav = favoriteRepository.findById(favId).orElseGet(() -> {
            try {
                FavoriteEntity created = new FavoriteEntity();
                created.setId(favId);
                created.setSavedPriceFcfa(listing.getPriceFcfa());
                return favoriteRepository.save(created);
            } catch (DataIntegrityViolationException ex) {
                return favoriteRepository.findById(favId).orElseThrow(() -> ex);
            }
        });
        return toResponse(fav, listing);
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.FavoriteResponse> list(UUID userId) {
        List<FavoriteEntity> favs = favoriteRepository.findAllByIdUserId(userId);
        if (favs.isEmpty()) {
            return List.of();
        }
        List<UUID> listingIds = favs.stream().map(f -> f.getId().getListingId()).toList();
        Map<UUID, ListingEntity> byId = listingRepository.findAllById(listingIds).stream()
                .filter(l -> ListingService.PUBLIC_STATUSES.contains(l.getStatus()))
                .collect(Collectors.toMap(ListingEntity::getId, Function.identity()));

        return favs.stream()
                .filter(f -> byId.containsKey(f.getId().getListingId()))
                .map(f -> toResponse(f, byId.get(f.getId().getListingId())))
                .toList();
    }

    @Transactional
    public void remove(UUID userId, UUID listingId) {
        favoriteRepository.deleteById(new FavoriteId(userId, listingId));
    }

    private CatalogDtos.FavoriteResponse toResponse(FavoriteEntity fav, ListingEntity listing) {
        Long saved = fav.getSavedPriceFcfa();
        Long current = listing.getPriceFcfa();
        boolean dropped = saved != null && current != null && current < saved;
        Long delta = (saved != null && current != null) ? (current - saved) : null;

        return new CatalogDtos.FavoriteResponse(
                listing.getId(),
                listing.getRefCode(),
                listing.getTitle(),
                listing.getPillar(),
                listing.getCity(),
                listing.getStatus(),
                saved,
                current,
                dropped,
                delta
        );
    }
}
