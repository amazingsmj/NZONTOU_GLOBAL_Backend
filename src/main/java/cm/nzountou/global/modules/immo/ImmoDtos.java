package cm.nzountou.global.modules.immo;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public final class ImmoDtos {

    private ImmoDtos() {
    }

    public record CreatePropertyRequest(
            @NotNull ImmoCategory category,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 5000) String description,
            @Size(max = 60) String city,
            @NotBlank @Size(max = 80) String neighborhood,
            @Positive Long priceFcfa,
            @Positive Integer pricePerSqmFcfa,
            @Min(0) Long commissionFcfa,
            @Positive @Digits(integer = 10, fraction = 2) BigDecimal areaSqm,
            boolean subdividable,
            @Positive Long monthlyRentFcfa,
            @NotNull LandTitleStatus titleStatus,
            boolean singleSignatory
    ) {}

    public record UpdatePropertyRequest(
            ImmoCategory category,
            @Size(min = 1, max = 180) String title,
            @Size(min = 1, max = 5000) String description,
            @Size(min = 1, max = 60) String city,
            @Size(min = 1, max = 80) String neighborhood,
            @Positive Long priceFcfa,
            @Positive Integer pricePerSqmFcfa,
            @Min(0) Long commissionFcfa,
            @Positive @Digits(integer = 10, fraction = 2) BigDecimal areaSqm,
            Boolean subdividable,
            @Positive Long monthlyRentFcfa,
            LandTitleStatus titleStatus,
            Boolean singleSignatory
    ) {}

    public record UpdateImmoStatusRequest(
            @NotNull ImmoOfferStatus status
    ) {}

    public record PropertyResponse(
            UUID id,
            String refCode,
            UUID ownerUserId,
            ImmoCategory category,
            String title,
            String description,
            String city,
            String neighborhood,
            Long priceFcfa,
            Integer pricePerSqmFcfa,
            Long commissionFcfa,
            BigDecimal areaSqm,
            boolean subdividable,
            Long monthlyRentFcfa,
            Double grossAnnualYieldPct,
            LandTitleStatus titleStatus,
            boolean singleSignatory,
            ImmoOfferStatus status,
            Instant expiresAt,
            Instant updatedAt
    ) {
        public static PropertyResponse from(PropertyEntity e, boolean includeCommission) {
            Double yield = null;
            if (e.getPriceFcfa() != null && e.getPriceFcfa() > 0 && e.getMonthlyRentFcfa() != null && e.getMonthlyRentFcfa() > 0) {
                yield = BigDecimal.valueOf(e.getMonthlyRentFcfa() * 1200.0 / e.getPriceFcfa())
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();
            }
            return new PropertyResponse(
                    e.getId(), e.getRefCode(), e.getOwnerUserId(), e.getCategory(), e.getTitle(),
                    e.getDescription(), e.getCity(), e.getNeighborhood(), e.getPriceFcfa(),
                    e.getPricePerSqmFcfa(), includeCommission ? e.getCommissionFcfa() : null,
                    e.getAreaSqm(), e.isSubdividable(), e.getMonthlyRentFcfa(), yield,
                    e.getTitleStatus(), e.isSingleSignatory(), e.getStatus(), e.getExpiresAt(), e.getUpdatedAt()
            );
        }
    }
}
