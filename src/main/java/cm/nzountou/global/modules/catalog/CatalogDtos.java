package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.domain.enums.AlertChannel;
import cm.nzountou.global.domain.enums.ListingStatus;
import cm.nzountou.global.domain.enums.PillarCode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CreateListingRequest(
            @NotNull PillarCode pillar,
            @NotBlank @Size(max = 40) String subtype,
            @NotBlank @Size(max = 180) String title,
            @Size(max = 10000) String description,
            @Min(0) Long priceFcfa,
            @Min(0) Long commissionFcfa,
            @Size(max = 60) String city,
            @Size(max = 80) String neighborhood,
            @Min(0) Integer stockTotal,
            Map<String, Object> attributesJson
    ) {}

    public record UpdateListingStatusRequest(
            @NotNull ListingStatus status
    ) {}

    /**
     * DTO public strict : n'expose JAMAIS commissionFcfa ni de données internes apporteur.
     */
    public record PublicListingResponse(
            UUID id,
            String refCode,
            String slug,
            PillarCode pillar,
            String subtype,
            String title,
            String description,
            Long priceFcfa,
            String city,
            String neighborhood,
            ListingStatus status,
            Integer stockRemaining,
            Map<String, Object> attributesJson,
            int waClicks,
            Instant lastConfirmedAt,
            Instant createdAt
    ) {
        public static PublicListingResponse from(ListingEntity l) {
            return new PublicListingResponse(
                    l.getId(),
                    l.getRefCode(),
                    l.getSlug(),
                    l.getPillar(),
                    l.getSubtype(),
                    l.getTitle(),
                    l.getDescription(),
                    l.getPriceFcfa(),
                    l.getCity(),
                    l.getNeighborhood(),
                    l.getStatus(),
                    l.getStockRemaining(),
                    l.getAttributesJson(),
                    l.getWaClicks(),
                    l.getLastConfirmedAt(),
                    l.getCreatedAt()
            );
        }
    }

    public record PublicListingPageResponse(
            List<PublicListingResponse> items,
            long total,
            int page,
            int size
    ) {}

    public record ListingDetailResponse(
            UUID id,
            String refCode,
            String slug,
            UUID ownerId,
            PillarCode pillar,
            String subtype,
            String title,
            String description,
            Long priceFcfa,
            long commissionFcfa,
            String city,
            String neighborhood,
            ListingStatus status,
            Integer stockTotal,
            Integer stockRemaining,
            Map<String, Object> attributesJson,
            int waClicks,
            Instant lastConfirmedAt,
            Instant createdAt
    ) {
        public static ListingDetailResponse from(ListingEntity l) {
            return new ListingDetailResponse(
                    l.getId(),
                    l.getRefCode(),
                    l.getSlug(),
                    l.getOwnerId(),
                    l.getPillar(),
                    l.getSubtype(),
                    l.getTitle(),
                    l.getDescription(),
                    l.getPriceFcfa(),
                    l.getCommissionFcfa(),
                    l.getCity(),
                    l.getNeighborhood(),
                    l.getStatus(),
                    l.getStockTotal(),
                    l.getStockRemaining(),
                    l.getAttributesJson(),
                    l.getWaClicks(),
                    l.getLastConfirmedAt(),
                    l.getCreatedAt()
            );
        }
    }

    public record ShareLinkResponse(
            String refCode,
            String shortUrl,
            boolean commissionHidden,
            String openGraphTitle,
            Long priceFcfa,
            String whatsappText
    ) {}

    public record WaClickResponse(
            String refCode,
            int waClicks
    ) {}

    public record AddFavoriteRequest(
            @NotNull UUID listingId
    ) {}

    public record FavoriteResponse(
            UUID listingId,
            String refCode,
            String title,
            PillarCode pillar,
            String city,
            ListingStatus status,
            Long savedPriceFcfa,
            Long currentPriceFcfa,
            boolean priceDropped,
            Long priceDeltaFcfa
    ) {}

    public record CreateAlertRequest(
            @NotNull PillarCode pillar,
            Map<String, Object> criteriaJson,
            AlertChannel channel
    ) {}

    public record AlertResponse(
            UUID id,
            PillarCode pillar,
            Map<String, Object> criteriaJson,
            AlertChannel channel,
            boolean active
    ) {
        public static AlertResponse from(AlertEntity a) {
            return new AlertResponse(
                    a.getId(),
                    a.getPillar(),
                    a.getCriteriaJson(),
                    a.getChannel(),
                    a.isActive()
            );
        }
    }
}
