package cm.nzountou.global.modules.media;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping("/presign")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public MediaDtos.PresignResponse presign(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody MediaDtos.PresignRequest req
    ) {
        return mediaService.presignUpload(principal, req);
    }

    @PostMapping("/assets/{assetId}/uploaded")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public MediaDtos.MediaAssetResponse notifyUploaded(
            @PathVariable UUID assetId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return mediaService.notifyUploaded(assetId, principal);
    }

    @GetMapping("/assets/{domain}/{entityId}")
    public List<MediaDtos.MediaAssetResponse> listAssets(
            @PathVariable ServiceDomain domain,
            @PathVariable UUID entityId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return mediaService.listAssets(domain, entityId, principal);
    }

    @GetMapping("/assets/{assetId}/download-url")
    @PreAuthorize("isAuthenticated()")
    public MediaDtos.DownloadUrlResponse getDownloadUrl(
            @PathVariable UUID assetId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return mediaService.getDownloadUrl(assetId, principal);
    }

    @PatchMapping("/assets/{assetId}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public MediaDtos.MediaAssetResponse updateAsset(
            @PathVariable UUID assetId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody MediaDtos.UpdateAssetRequest req
    ) {
        return mediaService.updateAsset(assetId, principal, req);
    }

    @DeleteMapping("/assets/{assetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void deleteAsset(
            @PathVariable UUID assetId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        mediaService.deleteAsset(assetId, principal);
    }

    @PatchMapping("/assets/{assetId}/scan")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public MediaDtos.MediaAssetResponse updateScan(
            @PathVariable UUID assetId,
            @Valid @RequestBody MediaDtos.ScanUpdateRequest req
    ) {
        return mediaService.updateScanStatus(assetId, req);
    }

    @GetMapping("/duplicates")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<MediaDtos.DuplicateFlagResponse> listDuplicates() {
        return mediaService.listUnresolvedDuplicates();
    }

    @PostMapping("/duplicates/{flagId}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public MediaDtos.DuplicateFlagResponse resolveDuplicate(@PathVariable UUID flagId) {
        return mediaService.resolveDuplicate(flagId);
    }
}
