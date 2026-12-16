package cm.nzountou.global.modules.media;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.common.OfferCodeUtils;
import cm.nzountou.global.common.OfferOwnershipProvider;
import cm.nzountou.global.modules.iam.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MediaService {

    private final MediaAssetRepository assetRepository;
    private final DuplicateFlagRepository duplicateFlagRepository;
    private final PresignedUrlGateway presignedUrlGateway;
    private final Map<String, OfferOwnershipProvider> ownershipProviders;

    public MediaService(
            MediaAssetRepository assetRepository,
            DuplicateFlagRepository duplicateFlagRepository,
            PresignedUrlGateway presignedUrlGateway,
            List<OfferOwnershipProvider> ownershipProviders
    ) {
        this.assetRepository = assetRepository;
        this.duplicateFlagRepository = duplicateFlagRepository;
        this.presignedUrlGateway = presignedUrlGateway;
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

        VisibilityLevel resolvedVisibility = resolveVisibility(req);
        if (req.isCover()) {
            assetRepository.clearExistingCover(req.domain(), req.entityId());
        }

        String sanitized = req.fileName().replaceAll("[^a-zA-Z0-9._-]", "_");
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

        if (req.perceptualHash() != null) {
            List<MediaAssetEntity> matches = assetRepository.findByPerceptualHashAndEntityIdNot(req.perceptualHash(), req.entityId());
            for (MediaAssetEntity match : matches) {
                if (match.getDomain() == req.domain()) {
                    DuplicateFlagEntity flag = new DuplicateFlagEntity();
                    flag.setDomain(req.domain());
                    flag.setSourceEntityId(match.getEntityId());
                    flag.setSuspectEntityId(req.entityId());
                    flag.setSimilarityScore((short) 100);
                    duplicateFlagRepository.save(flag);
                }
            }
        }

        String uploadUrl = presignedUrlGateway.presignQuarantinePut(storageKey, req.contentType());
        return new MediaDtos.PresignResponse(saved.getId(), saved.getStorageKey(), uploadUrl, saved.getVisibility(), saved.getScanStatus());
    }

    @Transactional(readOnly = true)
    public List<MediaDtos.MediaAssetResponse> listAssets(
            ServiceDomain domain,
            UUID entityId,
            AuthenticatedUser principal
    ) {
        List<MediaAssetEntity> rows = (principal != null && principal.isAdminOrAbove())
                ? assetRepository.findByDomainAndEntityIdOrderBySortOrderAsc(domain, entityId)
                : assetRepository.findByDomainAndEntityIdAndVisibilityAndScanStatusOrderBySortOrderAsc(
                        domain, entityId, VisibilityLevel.PUBLIC, ScanStatus.CLEAN
                );
        return rows.stream().map(MediaDtos.MediaAssetResponse::from).toList();
    }

    @Transactional
    public MediaDtos.MediaAssetResponse updateScanStatus(UUID assetId, MediaDtos.ScanUpdateRequest req) {
        MediaAssetEntity asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Média introuvable"));
        asset.setScanStatus(req.scanStatus());
        if (req.scanStatus() == ScanStatus.INFECTED) {
            asset.setCover(false);
        }
        if (req.thumbKey() != null) {
            asset.setThumbKey(req.thumbKey());
        }
        return MediaDtos.MediaAssetResponse.from(assetRepository.save(asset));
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

    private VisibilityLevel resolveVisibility(MediaDtos.PresignRequest req) {
        if (req.kind() == AssetKind.PDF || req.kind() == AssetKind.DOCX) {
            return VisibilityLevel.PRIVATE_VAULT;
        }
        return req.visibility() != null ? req.visibility() : VisibilityLevel.PUBLIC;
    }
}
