package cm.nzountou.global.modules.travel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TravelDtos {

    private TravelDtos() {}

    public record CreateTravelOfferRequest(
            @NotNull ProgramType programType,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 5000) String description,
            @NotBlank @Size(max = 80) String destinationCountry,
            @Size(max = 60) String departureCity,
            @Size(max = 120) String eligibilityLevel,
            @Size(max = 5000) String requiredDocs,
            @PositiveOrZero Long priceFcfa,
            boolean installmentAllowed
    ) {}

    public record UpdateTravelOfferRequest(
            ProgramType programType,
            @Size(min = 1, max = 180) String title,
            @Size(min = 1, max = 5000) String description,
            @Size(min = 1, max = 80) String destinationCountry,
            @Size(min = 1, max = 60) String departureCity,
            @Size(max = 120) String eligibilityLevel,
            @Size(max = 5000) String requiredDocs,
            @PositiveOrZero Long priceFcfa,
            Boolean installmentAllowed
    ) {}

    public record UpdateTravelStatusRequest(@NotNull TravelOfferStatus status) {}

    public record CreateTravelFileRequest(
            @NotBlank @Size(max = 120) String applicantName,
            @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format E.164 requis (ex. +237690000000)")
            @Size(max = 20) String applicantPhone
    ) {}

    public record UpdateTravelFileStageRequest(@NotNull FileStage stage) {}

    public record TravelOfferResponse(
            UUID id,
            String refCode,
            UUID ownerUserId,
            ProgramType programType,
            String title,
            String description,
            String destinationCountry,
            String departureCity,
            String eligibilityLevel,
            String requiredDocs,
            Long priceFcfa,
            boolean installmentAllowed,
            TravelOfferStatus status,
            Instant updatedAt
    ) {
        public static TravelOfferResponse from(TravelOfferEntity e) {
            return new TravelOfferResponse(
                    e.getId(),
                    e.getRefCode(),
                    e.getOwnerUserId(),
                    e.getProgramType(),
                    e.getTitle(),
                    e.getDescription(),
                    e.getDestinationCountry(),
                    e.getDepartureCity(),
                    e.getEligibilityLevel(),
                    e.getRequiredDocs(),
                    e.getPriceFcfa(),
                    e.isInstallmentAllowed(),
                    e.getStatus(),
                    e.getUpdatedAt()
            );
        }
    }

    public record TravelFileResponse(
            UUID id,
            UUID travelOfferId,
            UUID applicantUserId,
            String applicantName,
            String applicantPhone,
            FileStage stage,
            Instant updatedAt
    ) {
        public static TravelFileResponse from(TravelFileEntity f) {
            return new TravelFileResponse(
                    f.getId(),
                    f.getTravelOfferId(),
                    f.getApplicantUserId(),
                    f.getApplicantName(),
                    f.getApplicantPhone(),
                    f.getStage(),
                    f.getUpdatedAt()
            );
        }
    }
}
