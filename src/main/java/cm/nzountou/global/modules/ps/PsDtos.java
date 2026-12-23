package cm.nzountou.global.modules.ps;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PsDtos {

    private PsDtos() {}

    public record CreateOptionInput(
            @NotBlank @Size(max = 120) String label,
            @PositiveOrZero @Max(100_000_000_000L) long extraPriceFcfa,
            boolean mandatory
    ) {}

    public record CreateServicePackageRequest(
            @NotNull ServiceCategory category,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 5000) String description,
            @NotBlank @Size(max = 5000) String deliverables,
            @PositiveOrZero @Max(100_000_000_000L) Long basePriceFcfa,
            @Positive Short deliveryDays,
            @Size(max = 60) String city,
            @Size(max = 30) @Valid List<CreateOptionInput> options
    ) {}

    public record UpdateServicePackageRequest(
            ServiceCategory category,
            @Size(min = 1, max = 180) String title,
            @Size(min = 1, max = 5000) String description,
            @Size(min = 1, max = 5000) String deliverables,
            @PositiveOrZero @Max(100_000_000_000L) Long basePriceFcfa,
            @Positive Short deliveryDays,
            @Size(min = 1, max = 60) String city
    ) {}

    public record UpdatePsStatusRequest(@NotNull PsOfferStatus status) {}

    public record CalculateQuoteRequest(@Size(max = 50) List<UUID> optionIds) {}

    public record ServiceOptionResponse(
            UUID id,
            UUID packageId,
            String label,
            long extraPriceFcfa,
            boolean mandatory
    ) {
        public static ServiceOptionResponse from(ServiceOptionEntity o) {
            return new ServiceOptionResponse(
                    o.getId(),
                    o.getPackageId(),
                    o.getLabel(),
                    o.getExtraPriceFcfa(),
                    o.isMandatory()
            );
        }
    }

    public record ServicePackageResponse(
            UUID id,
            String refCode,
            UUID ownerUserId,
            ServiceCategory category,
            String title,
            String description,
            String deliverables,
            Long basePriceFcfa,
            Short deliveryDays,
            String city,
            PsOfferStatus status,
            Instant updatedAt,
            List<ServiceOptionResponse> options
    ) {
        public static ServicePackageResponse from(ServicePackageEntity p, List<ServiceOptionEntity> opts) {
            return new ServicePackageResponse(
                    p.getId(),
                    p.getRefCode(),
                    p.getOwnerUserId(),
                    p.getCategory(),
                    p.getTitle(),
                    p.getDescription(),
                    p.getDeliverables(),
                    p.getBasePriceFcfa(),
                    p.getDeliveryDays(),
                    p.getCity(),
                    p.getStatus(),
                    p.getUpdatedAt(),
                    opts.stream().map(ServiceOptionResponse::from).toList()
            );
        }
    }

    public record QuoteResponse(
            String refCode,
            String title,
            long basePriceFcfa,
            List<ServiceOptionResponse> includedOptions,
            long totalFcfa,
            Short estimatedDeliveryDays
    ) {}
}
