package cm.nzountou.global.modules.media;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class MediaDtos {

    private MediaDtos() {
    }

    public record PresignRequest(
            @NotNull ServiceDomain domain,
            @NotNull UUID entityId,
            @NotNull AssetKind kind,
            VisibilityLevel visibility,
            @NotBlank @Size(max = 120) String fileName,
            @NotBlank @Size(max = 100) String contentType,
            boolean isCover,
            @Min(0) @Max(500) short sortOrder,
            @Pattern(regexp = "^[0-9a-fA-F]{64}$", message = "perceptualHash doit contenir 64 caractères hexadécimaux")
            @Size(min = 64, max = 64) String perceptualHash
    ) {}

    public record PresignResponse(
            UUID assetId,
            String storageKey,
            String uploadUrl,
            VisibilityLevel visibility,
            ScanStatus scanStatus
    ) {}

    public record DownloadUrlResponse(
            UUID assetId,
            VisibilityLevel visibility,
            String downloadUrl,
            int expiresInSeconds
    ) {}

    public record UpdateAssetRequest(
            Boolean isCover,
            @Min(0) @Max(500) Short sortOrder
    ) {}

    public record ScanUpdateRequest(
            @NotNull ScanStatus scanStatus,
            @Pattern(regexp = "^(?=.{1,512}$)(?!.*\\.\\.)[a-zA-Z0-9][a-zA-Z0-9/._-]*$",
                    message = "thumbKey doit être un chemin relatif sûr")
            @Size(max = 512) String thumbKey
    ) {}

    public record WorkerScanCallbackRequest(
            @NotNull UUID assetId,
            @NotNull ScanStatus scanStatus,
            @Pattern(regexp = "^(?=.{1,512}$)(?!.*\\.\\.)[a-zA-Z0-9][a-zA-Z0-9/._-]*$",
                    message = "thumbKey doit être un chemin relatif sûr")
            @Size(max = 512) String thumbKey,
            @Pattern(regexp = "^[0-9a-fA-F]{64}$", message = "perceptualHash doit contenir 64 caractères hexadécimaux")
            @Size(min = 64, max = 64) String perceptualHash
    ) {}

    public record MediaAssetResponse(
            UUID id,
            ServiceDomain domain,
            UUID entityId,
            UUID uploadedBy,
            AssetKind kind,
            VisibilityLevel visibility,
            String storageKey,
            String thumbKey,
            boolean isCover,
            short sortOrder,
            ScanStatus scanStatus,
            Instant createdAt
    ) {
        public static MediaAssetResponse from(MediaAssetEntity e) {
            return new MediaAssetResponse(
                    e.getId(), e.getDomain(), e.getEntityId(), e.getUploadedBy(), e.getKind(),
                    e.getVisibility(), e.getStorageKey(), e.getThumbKey(), e.isCover(),
                    e.getSortOrder(), e.getScanStatus(), e.getCreatedAt()
            );
        }
    }

    public record DuplicateFlagResponse(
            UUID id,
            ServiceDomain domain,
            UUID sourceEntityId,
            UUID suspectEntityId,
            short similarityScore,
            Instant resolvedAt
    ) {
        public static DuplicateFlagResponse from(DuplicateFlagEntity f) {
            return new DuplicateFlagResponse(
                    f.getId(), f.getDomain(), f.getSourceEntityId(), f.getSuspectEntityId(),
                    f.getSimilarityScore(), f.getResolvedAt()
            );
        }
    }
}
