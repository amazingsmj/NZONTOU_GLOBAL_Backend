package cm.nzountou.global.modules.feed;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class FeedDtos {

    private FeedDtos() {
    }

    public record FeedItemResponse(
            UUID id,
            PillarCode pillar,
            String refCode,
            String slug,
            UUID ownerUserId,
            String title,
            String summary,
            Long priceFcfa,
            String city,
            String neighborhood,
            String coverUrl,
            ItemStatus status,
            int waClicks,
            Instant expiresAt,
            Instant publishedAt
    ) {
        public static FeedItemResponse from(FeedItemEntity e) {
            return new FeedItemResponse(
                    e.getId(), e.getPillar(), e.getRefCode(), e.getSlug(), e.getOwnerUserId(),
                    e.getTitle(), e.getSummary(), e.getPriceFcfa(), e.getCity(), e.getNeighborhood(),
                    e.getCoverUrl(), e.getStatus(), e.getWaClicks(), e.getExpiresAt(), e.getPublishedAt()
            );
        }
    }

    public record ReportUnavailableRequest(
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format E.164 requis") @Size(max = 20) String buyerPhone,
            @Size(max = 280) String notes
    ) {}

    public record ReportUnavailableResponse(
            UUID leadId,
            String refCode,
            boolean reportedUnavailable
    ) {}

    public record FavoriteRequest(
            @NotNull UUID feedItemId
    ) {}

    public record FavoriteResponse(
            UUID feedItemId,
            String refCode,
            PillarCode pillar,
            String title,
            Long savedPriceFcfa,
            Long currentPriceFcfa,
            boolean priceDropped,
            Long priceDeltaFcfa,
            ItemStatus status
    ) {}

    public record AlertRequest(
            PillarCode pillar,
            @Size(max = 60) String city,
            @Positive Long maxPriceFcfa,
            @Size(max = 100) String keyword,
            AlertChannel channel
    ) {}

    public record AlertToggleRequest(
            @NotNull Boolean active
    ) {}

    public record AlertMatchesResponse(
            UUID alertId,
            PillarCode pillar,
            String city,
            Long maxPriceFcfa,
            String keyword,
            int matchCount,
            List<FeedItemResponse> items
    ) {}

    public record AlertResponse(
            UUID id,
            PillarCode pillar,
            String city,
            Long maxPriceFcfa,
            String keyword,
            AlertChannel channel,
            boolean active
    ) {
        public static AlertResponse from(AlertEntity a) {
            return new AlertResponse(
                    a.getId(), a.getPillar(), a.getCity(), a.getMaxPriceFcfa(),
                    a.getKeyword(), a.getChannel(), a.isActive()
            );
        }
    }

    public record CreateLeadRequest(
            @NotNull UUID feedItemId,
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format E.164 requis") @Size(max = 20) String buyerPhone,
            @Size(max = 280) String notes
    ) {}

    public record UpdateLeadStageRequest(
            @NotNull ContactStage stage,
            @Size(max = 280) String notes
    ) {}

    public record ContactLeadResponse(
            UUID id,
            UUID feedItemId,
            UUID buyerUserId,
            UUID partnerUserId,
            String buyerPhone,
            ContactStage stage,
            boolean reportedUnavailable,
            String notes,
            Instant updatedAt
    ) {
        public static ContactLeadResponse from(ContactLeadEntity c) {
            return new ContactLeadResponse(
                    c.getId(), c.getFeedItemId(), c.getBuyerUserId(), c.getPartnerUserId(),
                    c.getBuyerPhone(), c.getStage(), c.isReportedUnavailable(), c.getNotes(), c.getUpdatedAt()
            );
        }
    }
}
