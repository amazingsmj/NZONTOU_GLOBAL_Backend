package cm.nzountou.global.modules.media;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.config.NzountouProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Webhook interne authentifié par HMAC-SHA256 + Nonce anti-rejeu permettant au conteneur Workers Python
 * de notifier le résultat du scan antivirus ClamAV, de la miniature WebP et du hash perceptuel.
 */
@RestController
@RequestMapping("/api/v1/webhooks/workers")
public class WorkerMediaCallbackController {

    private static final long MAX_TIMESTAMP_DRIFT_SECONDS = 300L;
    private static final String SIG_PREFIX = "sha256=";
    private static final Pattern NONCE_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{16,64}$");

    private final MediaService mediaService;
    private final NzountouProperties properties;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final WorkerNonceStore nonceStore;

    public WorkerMediaCallbackController(
            MediaService mediaService,
            NzountouProperties properties,
            ObjectMapper objectMapper,
            Validator validator,
            WorkerNonceStore nonceStore
    ) {
        this.mediaService = mediaService;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.nonceStore = nonceStore;
    }

    @PostMapping("/media-scan")
    public MediaDtos.MediaAssetResponse onMediaScanCompleted(
            @RequestHeader(value = "X-Worker-Timestamp", required = false) String timestampHeader,
            @RequestHeader(value = "X-Worker-Nonce", required = false) String nonceHeader,
            @RequestHeader(value = "X-Worker-Signature", required = false) String signatureHeader,
            @RequestBody String rawBody
    ) {
        verifyHmacAndAntiReplay(timestampHeader, nonceHeader, signatureHeader, rawBody);

        MediaDtos.WorkerScanCallbackRequest req;
        try {
            req = objectMapper.readValue(rawBody, MediaDtos.WorkerScanCallbackRequest.class);
        } catch (JsonProcessingException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Payload JSON webhook invalide");
        }

        Set<ConstraintViolation<MediaDtos.WorkerScanCallbackRequest>> violations = validator.validate(req);
        if (!violations.isEmpty()) {
            String msg = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .findFirst()
                    .orElse("Paramètres invalides");
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", msg);
        }

        return mediaService.applyWorkerScanResult(req);
    }

    private void verifyHmacAndAntiReplay(
            String timestampHeader,
            String nonceHeader,
            String signatureHeader,
            String rawBody
    ) {
        if (timestampHeader == null || timestampHeader.isBlank()
                || nonceHeader == null || nonceHeader.isBlank()
                || signatureHeader == null || signatureHeader.isBlank()) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "MISSING_WORKER_SIGNATURE", "En-têtes de signature worker manquants");
        }
        String nonce = nonceHeader.trim();
        if (!NONCE_PATTERN.matcher(nonce).matches()) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_WORKER_NONCE", "Nonce worker invalide");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampHeader.trim());
        } catch (NumberFormatException ex) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_WORKER_TIMESTAMP", "Timestamp worker invalide");
        }

        // Vérification HMAC d'abord pour éviter le poisoning du store de nonces par des requêtes non signées
        String signedPayload = timestampHeader.trim() + "." + nonce + "." + (rawBody != null ? rawBody : "");
        String expectedHex = CryptoUtils.hmacSha256Hex(properties.getSecurity().getWorkerHmacSecret(), signedPayload);
        String expectedHeader = SIG_PREFIX + expectedHex;
        if (!CryptoUtils.constantTimeEquals(expectedHeader, signatureHeader.trim().toLowerCase(Locale.ROOT))) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_WORKER_SIGNATURE", "Signature worker invalide");
        }

        long now = Instant.now().getEpochSecond();
        if (Math.abs(now - timestamp) > MAX_TIMESTAMP_DRIFT_SECONDS) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "EXPIRED_WORKER_SIGNATURE", "Signature worker expirée");
        }

        if (!nonceStore.claimNonce(nonce)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "WORKER_NONCE_REUSED", "Requête webhook déjà traitée (rejeu bloqué)");
        }
    }
}
