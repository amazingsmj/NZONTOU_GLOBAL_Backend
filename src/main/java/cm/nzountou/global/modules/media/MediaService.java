package cm.nzountou.global.modules.media;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.OfferCodeUtils;
import cm.nzountou.global.common.OfferOwnershipProvider;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.outbox.OutboxPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MediaService {

    private static final Map<AssetKind, Set<String>> ALLOWED_MIME_BY_KIND = Map.of(
            AssetKind.IMAGE, Set.of("image/jpeg", "image/png", "image/webp", "image/avif"),
            AssetKind.VIDEO, Set.of("video/mp4", "video/webm", "video/quicktime"),
            AssetKind.PDF, Set.of("application/pdf"),
            AssetKind.DOCX, Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    );

    private static final Map<AssetKind, Set<String>> ALLOWED_EXT_BY_KIND = Map.of(
            AssetKind.IMAGE, Set.of(".jpg", ".jpeg", ".png", ".webp", ".avif"),
            AssetKind.VIDEO, Set.of(".mp4", ".webm", ".mov"),
            AssetKind.PDF, Set.of(".pdf"),
            AssetKind.DOCX, Set.of(".docx")
    );

    private final MediaAssetRepository assetRepository;
    private final DuplicateFlagRepository duplicateFlagRepository;
    private final PresignedUrlGateway presignedUrlGateway;
    private final OutboxPublisher outboxPublisher;
    private final Map<String, OfferOwnershipProvider> ownershipProviders;

    public MediaService(
            MediaAssetRepository assetRepository,
            DuplicateFlagRepository duplicateFlagRepository,
            PresignedUrlGateway presignedUrlGateway,
            OutboxPublisher outboxPublisher,
            List<OfferOwnershipProvider> ownershipProviders
    ) {
        this.assetRepository = assetRepository;
        this.duplicateFlagRepository = duplicateFlagRepository;
        this.presignedUrlGateway = presignedUrlGateway;
        this.outboxPublisher = outboxPublisher;
        this.ownershipProviders = ownershipProviders.stream()
                .collect(Collectors.toMap(OfferOwnershipProvider::domainName, Function.identity()));
    }

    @Transactional
    public MediaDtos.PresignResponse presignUpload(AuthenticatedUser principal, MediaDtos.PresignRequest req) {
        OfferOwnershipProvider provider = ownershipProviders.get(req.domain().name());
        if (provider == null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_DOMAIN", "Domaine média non supporté");
        }
        UUID ownerUserId = provider.findOwnerUserId(req.entityId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", "Offre cible introuvable"));
        OfferCodeUtils.assertCanModifyOffer(principal, ownerUserId);

        String normalizedMime = validateContentType(req.kind(), req.contentType());
        String sanitized = validateFileNameAndSanitize(req.kind(), req.fileName());
        VisibilityLevel resolvedVisibility = resolveVisibility(req);
        if (req.isCover()) {
            assetRepository.clearExistingCover(req.domain(), req.entityId());
        }

        String storageKey = req.domain().name().toLowerCase(Locale.ROOT)
                + "/" + req.entityId()
                + "/" + UUID.randomUUID() + "-" + sanitized;

        MediaAssetEntity asset = new MediaAssetEntity();
        asset.setDomain(req.domain());
        asset.setEntityId(req.entityId());
        asset.setUploadedBy(principal.id());
        asset.setKind(req.kind());
        asset.setVisibility(resolvedVisibility);
        asset.setStorageKey(storageKey);
        asset.setCover(req.isCover());
        asset.setSortOrder(req.sortOrder());
        asset.setPerceptualHash(req.perceptualHash());
        asset.setScanStatus(ScanStatus.PENDING);

        MediaAssetEntity saved = assetRepository.save(asset);
        detectDuplicatesIfPresent(req.domain(), req.entityId(), req.perceptualHash());

        String uploadUrl = presignedUrlGateway.presignQuarantinePut(storageKey, normalizedMime);
        return new MediaDtos.PresignResponse(saved.getId(), saved.getStorageKey(), uploadUrl, saved.getVisibility(), saved.getScanStatus());
    }

    @Transactional
    public MediaDtos.MediaAssetResponse notifyUploaded(UUID assetId, AuthenticatedUser principal) {
        MediaAssetEntity asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        OfferOwnershipProvider provider = ownershipProviders.get(asset.getDomain().name());
        UUID ownerUserId = provider != null
                ? provider.findOwnerUserId(asset.getEntityId())
                        .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", "Offre cible introuvable"))
                : null;
        OfferCodeUtils.assertCanModifyOffer(principal, ownerUserId);
        if (asset.getScanStatus() != ScanStatus.PENDING) {
            throw new DomainException(HttpStatus.CONFLICT, "ALREADY_SCANNED", "Ce média a déjà été traité");
        }

        outboxPublisher.publishMediaScanRequest(
                asset.getId(),
                asset.getDomain().name(),
                asset.getEntityId(),
                asset.getKind().name(),
                asset.getVisibility().name(),
                asset.getStorageKey(),
                asset.isCover()
        );
        return MediaDtos.MediaAssetResponse.from(asset);
    }

    @Transactional(readOnly = true)
    public List<MediaDtos.MediaAssetResponse> listAssets(
            ServiceDomain domain,
            UUID entityId,
            AuthenticatedUser principal
    ) {
        boolean isPrivilegedViewer = principal != null && (principal.isAdminOrAbove()
                || (principal.role() != UserRole.BUYER
                && Optional.ofNullable(ownershipProviders.get(domain.name()))
                .flatMap(p -> p.findOwnerUserId(entityId))
                .map(owner -> owner.equals(principal.id()))
                .orElse(false)));
        List<MediaAssetEntity> rows = isPrivilegedViewer
                ? assetRepository.findByDomainAndEntityIdOrderBySortOrderAsc(domain, entityId)
                : assetRepository.findByDomainAndEntityIdAndVisibilityAndScanStatusOrderBySortOrderAsc(
                        domain, entityId, VisibilityLevel.PUBLIC, ScanStatus.CLEAN
                );
        return rows.stream().map(MediaDtos.MediaAssetResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MediaDtos.DownloadUrlResponse getDownloadUrl(UUID assetId, AuthenticatedUser principal) {
        MediaAssetEntity asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        if (asset.getScanStatus() == ScanStatus.INFECTED) {
            throw new DomainException(HttpStatus.FORBIDDEN, "MEDIA_INFECTED", "Accès interdit à un média infecté");
        }
        if (asset.getScanStatus() == ScanStatus.PENDING) {
            throw new DomainException(HttpStatus.CONFLICT, "MEDIA_SCAN_PENDING", "Analyse antivirus toujours en cours");
        }
        if (asset.getVisibility() == VisibilityLevel.PRIVATE_VAULT) {
            OfferOwnershipProvider provider = ownershipProviders.get(asset.getDomain().name());
            UUID ownerUserId = provider != null
                    ? provider.findOwnerUserId(asset.getEntityId())
                            .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", "Offre cible introuvable"))
                    : null;
            OfferCodeUtils.assertCanModifyOffer(principal, ownerUserId);
            String url = presignedUrlGateway.presignDownloadGet(VisibilityLevel.PRIVATE_VAULT, asset.getStorageKey(), 300);
            return new MediaDtos.DownloadUrlResponse(asset.getId(), asset.getVisibility(), url, 300);
        }
        String url = presignedUrlGateway.presignDownloadGet(VisibilityLevel.PUBLIC, asset.getStorageKey(), 900);
        return new MediaDtos.DownloadUrlResponse(asset.getId(), asset.getVisibility(), url, 900);
    }

    @Transactional
    public MediaDtos.MediaAssetResponse updateAsset(UUID assetId, AuthenticatedUser principal, MediaDtos.UpdateAssetRequest req) {
        MediaAssetEntity asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        OfferOwnershipProvider provider = ownershipProviders.get(asset.getDomain().name());
        UUID ownerUserId = provider != null
                ? provider.findOwnerUserId(asset.getEntityId())
                        .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", "Offre cible introuvable"))
                : null;
        OfferCodeUtils.assertCanModifyOffer(principal, ownerUserId);

        if (Boolean.TRUE.equals(req.isCover())) {
            if (asset.getVisibility() != VisibilityLevel.PUBLIC || asset.getScanStatus() == ScanStatus.INFECTED) {
                throw new DomainException(HttpStatus.CONFLICT, "INVALID_COVER_ASSET", "Seul un média public non infecté peut être couverture");
            }
            assetRepository.clearExistingCover(asset.getDomain(), asset.getEntityId());
            asset.setCover(true);
        } else if (Boolean.FALSE.equals(req.isCover())) {
            asset.setCover(false);
        }
        if (req.sortOrder() != null) {
            asset.setSortOrder(req.sortOrder());
        }

        MediaAssetEntity saved = assetRepository.save(asset);
        if (saved.isCover() && saved.getScanStatus() == ScanStatus.CLEAN && saved.getVisibility() == VisibilityLevel.PUBLIC) {
            String coverUrl = saved.getThumbKey() != null ? saved.getThumbKey() : saved.getStorageKey();
            outboxPublisher.publishMediaCoverUpdate(saved.getEntityId(), coverUrl);
        }
        return MediaDtos.MediaAssetResponse.from(saved);
    }

    @Transactional
    public void deleteAsset(UUID assetId, AuthenticatedUser principal) {
        MediaAssetEntity asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        OfferOwnershipProvider provider = ownershipProviders.get(asset.getDomain().name());
        UUID ownerUserId = provider != null
                ? provider.findOwnerUserId(asset.getEntityId())
                        .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND", "Offre cible introuvable"))
                : null;
        OfferCodeUtils.assertCanModifyOffer(principal, ownerUserId);

        boolean wasCover = asset.isCover();
        ServiceDomain domain = asset.getDomain();
        UUID entityId = asset.getEntityId();
        assetRepository.delete(asset);
        assetRepository.flush();

        if (wasCover) {
            List<MediaAssetEntity> remaining = assetRepository
                    .findByDomainAndEntityIdAndVisibilityAndScanStatusOrderBySortOrderAsc(
                            domain, entityId, VisibilityLevel.PUBLIC, ScanStatus.CLEAN
                    );
            if (!remaining.isEmpty()) {
                MediaAssetEntity nextCover = remaining.get(0);
                nextCover.setCover(true);
                assetRepository.save(nextCover);
                String coverUrl = nextCover.getThumbKey() != null ? nextCover.getThumbKey() : nextCover.getStorageKey();
                outboxPublisher.publishMediaCoverUpdate(entityId, coverUrl);
            } else {
                outboxPublisher.publishMediaCoverUpdate(entityId, null);
            }
        }
    }

    @Transactional
    public MediaDtos.MediaAssetResponse updateScanStatus(UUID assetId, MediaDtos.ScanUpdateRequest req) {
        MediaAssetEntity asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        return applyScanUpdate(asset, req.scanStatus(), req.thumbKey());
    }

    @Transactional
    public MediaDtos.MediaAssetResponse applyWorkerScanResult(MediaDtos.WorkerScanCallbackRequest req) {
        MediaAssetEntity asset = assetRepository.findByIdForUpdate(req.assetId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        if (req.perceptualHash() != null && !req.perceptualHash().isBlank() && asset.getScanStatus() != ScanStatus.INFECTED) {
            asset.setPerceptualHash(req.perceptualHash().toLowerCase(Locale.ROOT));
        }
        MediaDtos.MediaAssetResponse response = applyScanUpdate(asset, req.scanStatus(), req.thumbKey());
        if (req.scanStatus() == ScanStatus.CLEAN && asset.getPerceptualHash() != null) {
            detectDuplicatesIfPresent(asset.getDomain(), asset.getEntityId(), asset.getPerceptualHash());
        }
        return response;
    }

    private MediaDtos.MediaAssetResponse applyScanUpdate(MediaAssetEntity asset, ScanStatus scanStatus, String thumbKey) {
        if (scanStatus == ScanStatus.PENDING) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_SCAN_STATUS", "Le statut cible doit être CLEAN ou INFECTED");
        }
        ScanStatus prevStatus = asset.getScanStatus();
        if (prevStatus == ScanStatus.INFECTED && scanStatus != ScanStatus.INFECTED) {
            throw new DomainException(HttpStatus.CONFLICT, "MEDIA_INFECTED_IMMUTABLE", "Un média infecté ne peut pas être reclassé CLEAN");
        }

        String normalizedThumb = (thumbKey != null && !thumbKey.isBlank()) ? thumbKey.trim() : null;
        if (prevStatus == ScanStatus.CLEAN && scanStatus == ScanStatus.CLEAN
                && (normalizedThumb == null || normalizedThumb.equals(asset.getThumbKey()))) {
            return MediaDtos.MediaAssetResponse.from(assetRepository.save(asset));
        }

        boolean wasCover = asset.isCover();
        asset.setScanStatus(scanStatus);
        if (scanStatus == ScanStatus.INFECTED) {
            asset.setCover(false);
        }
        if (normalizedThumb != null) {
            asset.setThumbKey(normalizedThumb);
        }
        MediaAssetEntity saved = assetRepository.save(asset);

        if (saved.getScanStatus() == ScanStatus.CLEAN && saved.isCover() && saved.getVisibility() == VisibilityLevel.PUBLIC) {
            String coverUrl = saved.getThumbKey() != null ? saved.getThumbKey() : saved.getStorageKey();
            outboxPublisher.publishMediaCoverUpdate(saved.getEntityId(), coverUrl);
        } else if (saved.getScanStatus() == ScanStatus.INFECTED && wasCover) {
            outboxPublisher.publishMediaCoverUpdate(saved.getEntityId(), null);
        }
        return MediaDtos.MediaAssetResponse.from(saved);
    }

    private void detectDuplicatesIfPresent(ServiceDomain domain, UUID entityId, String perceptualHash) {
        if (perceptualHash == null || perceptualHash.isBlank()) {
            return;
        }
        List<MediaAssetEntity> matches = assetRepository.findByPerceptualHashAndEntityIdNot(perceptualHash, entityId);
        for (MediaAssetEntity match : matches) {
            if (match.getDomain() == domain
                    && !duplicateFlagRepository.existsByDomainAndSourceEntityIdAndSuspectEntityId(domain, match.getEntityId(), entityId)) {
                DuplicateFlagEntity flag = new DuplicateFlagEntity();
                flag.setDomain(domain);
                flag.setSourceEntityId(match.getEntityId());
                flag.setSuspectEntityId(entityId);
                flag.setSimilarityScore((short) 100);
                duplicateFlagRepository.save(flag);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<MediaDtos.DuplicateFlagResponse> listUnresolvedDuplicates() {
        return duplicateFlagRepository.findByResolvedAtIsNull().stream()
                .map(MediaDtos.DuplicateFlagResponse::from)
                .toList();
    }

    @Transactional
    public MediaDtos.DuplicateFlagResponse resolveDuplicate(UUID flagId) {
        DuplicateFlagEntity flag = duplicateFlagRepository.findById(flagId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "DUPLICATE_FLAG_NOT_FOUND", "Alerte doublon introuvable"));
        if (flag.getResolvedAt() == null) {
            flag.setResolvedAt(Instant.now());
            flag = duplicateFlagRepository.save(flag);
        }
        return MediaDtos.DuplicateFlagResponse.from(flag);
    }

    private String validateContentType(AssetKind kind, String rawContentType) {
        String normalized = rawContentType == null ? "" : rawContentType.trim().toLowerCase(Locale.ROOT);
        Set<String> allowed = ALLOWED_MIME_BY_KIND.get(kind);
        if (allowed == null || !allowed.contains(normalized)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_MEDIA_TYPE",
                    "Type MIME non autorisé pour " + kind + " : " + rawContentType);
        }
        return normalized;
    }

    private String validateFileNameAndSanitize(AssetKind kind, String rawFileName) {
        String sanitized = (rawFileName == null ? "" : rawFileName.trim()).replaceAll("[^a-zA-Z0-9._-]", "_");
        String lower = sanitized.toLowerCase(Locale.ROOT);
        Set<String> allowedExts = ALLOWED_EXT_BY_KIND.get(kind);
        boolean extOk = allowedExts != null && allowedExts.stream().anyMatch(lower::endsWith);
        if (!extOk) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_MEDIA_TYPE",
                    "Extension de fichier non autorisée pour " + kind);
        }
        return sanitized;
    }

    private VisibilityLevel resolveVisibility(MediaDtos.PresignRequest req) {
        if (req.kind() == AssetKind.PDF || req.kind() == AssetKind.DOCX) {
            return VisibilityLevel.PRIVATE_VAULT;
        }
        return req.visibility() != null ? req.visibility() : VisibilityLevel.PUBLIC;
    }
}
