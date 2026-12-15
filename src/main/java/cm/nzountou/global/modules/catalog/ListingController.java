package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.domain.enums.PillarCode;
import cm.nzountou.global.modules.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Locale;
import java.util.UUID;

@RestController
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping("/api/v1/listings")
    public CatalogDtos.PublicListingPageResponse search(
            @RequestParam(required = false) PillarCode pillar,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String neighborhood,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return listingService.searchPublic(pillar, city, neighborhood, minPrice, maxPrice, q, page, size);
    }

    @GetMapping("/api/v1/listings/{refOrSlug}")
    public CatalogDtos.PublicListingResponse getOne(@PathVariable String refOrSlug) {
        return listingService.getPublicByRefOrSlug(refOrSlug);
    }

    @PostMapping("/api/v1/listings")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.ListingDetailResponse create(
            @Valid @RequestBody CatalogDtos.CreateListingRequest req,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return listingService.create(req, actor);
    }

    @PatchMapping("/api/v1/listings/{id}/status")
    public CatalogDtos.ListingDetailResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody CatalogDtos.UpdateListingStatusRequest req,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return listingService.updateStatus(id, req.status(), actor);
    }

    @GetMapping("/api/v1/listings/{refCode}/share")
    public CatalogDtos.ShareLinkResponse share(
            @PathVariable String refCode,
            @RequestParam(defaultValue = "true") boolean hideCommission,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return listingService.buildShareLink(refCode, hideCommission, actor);
    }

    @PostMapping("/api/v1/listings/{refCode}/wa-click")
    public CatalogDtos.WaClickResponse waClick(@PathVariable String refCode) {
        return listingService.trackWaClick(refCode);
    }

    @GetMapping("/r/{refCode}")
    public ResponseEntity<Void> shortRedirect(@PathVariable String refCode) {
        CatalogDtos.PublicListingResponse listing = listingService.getPublicByRefOrSlug(refCode);
        String target = "/catalogue/" + listing.pillar().name().toLowerCase(Locale.ROOT) + "/" + listing.slug();
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
    }
}
