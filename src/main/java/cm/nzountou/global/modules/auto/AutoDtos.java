package cm.nzountou.global.modules.auto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AutoDtos {

    private AutoDtos() {
    }

    public record CreateVehicleRequest(
            @NotNull AutoCategory category,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 5000) String description,
            @NotBlank @Size(max = 60) String brand,
            @NotBlank @Size(max = 60) String model,
            @Min(1950) @Max(2035) Short modelYear,
            @Min(1) @Max(2000) Short horsepowerCv,
            TransmissionType transmission,
            SteeringSide steering,
            boolean engineUnopened,
            boolean neverUsedAsTaxi,
            @Size(max = 60) String city,
            @Positive Long priceFcfa,
            @Min(0) Long commissionFcfa
    ) {}

    public record UpdateVehicleRequest(
            AutoCategory category,
            @Size(min = 1, max = 180) String title,
            @Size(min = 1, max = 5000) String description,
            @Size(min = 1, max = 60) String brand,
            @Size(min = 1, max = 60) String model,
            @Min(1950) @Max(2035) Short modelYear,
            @Min(1) @Max(2000) Short horsepowerCv,
            TransmissionType transmission,
            SteeringSide steering,
            Boolean engineUnopened,
            Boolean neverUsedAsTaxi,
            @Size(min = 1, max = 60) String city,
            @Positive Long priceFcfa,
            @Min(0) Long commissionFcfa
    ) {}

    public record UpdateAutoStatusRequest(
            @NotNull AutoOfferStatus status
    ) {}

    public record VehicleResponse(
            UUID id,
            String refCode,
            UUID ownerUserId,
            AutoCategory category,
            String title,
            String description,
            String brand,
            String model,
            Short modelYear,
            Short horsepowerCv,
            TransmissionType transmission,
            SteeringSide steering,
            boolean engineUnopened,
            boolean neverUsedAsTaxi,
            String city,
            Long priceFcfa,
            Long commissionFcfa,
            AutoOfferStatus status,
            Instant expiresAt,
            Instant updatedAt
    ) {
        public static VehicleResponse from(VehicleEntity e, boolean includeCommission) {
            return new VehicleResponse(
                    e.getId(), e.getRefCode(), e.getOwnerUserId(), e.getCategory(), e.getTitle(),
                    e.getDescription(), e.getBrand(), e.getModel(), e.getModelYear(), e.getHorsepowerCv(),
                    e.getTransmission(), e.getSteering(), e.isEngineUnopened(), e.isNeverUsedAsTaxi(),
                    e.getCity(), e.getPriceFcfa(), includeCommission ? e.getCommissionFcfa() : null,
                    e.getStatus(), e.getExpiresAt(), e.getUpdatedAt()
            );
        }
    }
}
