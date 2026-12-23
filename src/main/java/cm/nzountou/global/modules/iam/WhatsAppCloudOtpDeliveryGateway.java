package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.config.NzountouProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Passerelle d'envoi des codes OTP via Meta WhatsApp Cloud API (activée lorsque {@code nzountou.whatsapp.enabled=true}).
 */
@Component
@ConditionalOnProperty(name = "nzountou.whatsapp.enabled", havingValue = "true")
public class WhatsAppCloudOtpDeliveryGateway implements OtpDeliveryGateway {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppCloudOtpDeliveryGateway.class);

    private final NzountouProperties properties;
    private final RestClient restClient;

    public WhatsAppCloudOtpDeliveryGateway(NzountouProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        NzountouProperties.Whatsapp wa = properties.getWhatsapp();
        if (wa.getPhoneNumberId() == null || wa.getPhoneNumberId().isBlank()
                || wa.getAccessToken() == null || wa.getAccessToken().isBlank()) {
            throw new IllegalStateException("WHATSAPP_PHONE_NUMBER_ID et WHATSAPP_API_TOKEN requis lorsque nzountou.whatsapp.enabled=true");
        }
        String baseUrl = wa.getApiUrl().endsWith("/") ? wa.getApiUrl().substring(0, wa.getApiUrl().length() - 1) : wa.getApiUrl();
        validateWhatsAppConfig(baseUrl, wa.getPhoneNumberId());
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + wa.getAccessToken())
                .build();
    }

    private void validateWhatsAppConfig(String baseUrl, String phoneNumberId) {
        URI uri = URI.create(baseUrl);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || host.isBlank()
                || "localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host)) {
            throw new IllegalStateException("nzountou.whatsapp.api-url doit être une URL HTTPS publique valide");
        }
        if (!phoneNumberId.matches("^[0-9]+$")) {
            throw new IllegalStateException("WHATSAPP_PHONE_NUMBER_ID doit être strictement numérique");
        }
    }

    @Override
    public void sendOtp(String phoneE164, String otpCode) {
        NzountouProperties.Whatsapp wa = properties.getWhatsapp();
        String toDigits = phoneE164.startsWith("+") ? phoneE164.substring(1) : phoneE164;

        Map<String, Object> body;
        if ("text".equalsIgnoreCase(wa.getOtpDeliveryMode())) {
            body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", toDigits,
                    "type", "text",
                    "text", Map.of(
                            "body", "Votre code de vérification NZOUNTOU GLOBAL est : " + otpCode + " (valable 5 min). Ne le partagez avec personne."
                    )
            );
        } else {
            body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", toDigits,
                    "type", "template",
                    "template", Map.of(
                            "name", wa.getOtpTemplateName(),
                            "language", Map.of("code", wa.getOtpTemplateLang()),
                            "components", List.of(
                                    Map.of(
                                            "type", "body",
                                            "parameters", List.of(Map.of("type", "text", "text", otpCode))
                                    ),
                                    Map.of(
                                            "type", "button",
                                            "sub_type", "url",
                                            "index", "0",
                                            "parameters", List.of(Map.of("type", "text", "text", otpCode))
                                    )
                            )
                    )
            );
        }

        try {
            restClient.post()
                    .uri("/{phoneNumberId}/messages", wa.getPhoneNumberId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            String masked = phoneE164.length() > 4 ? "***" + phoneE164.substring(phoneE164.length() - 4) : "***";
            log.info("OTP envoyé via WhatsApp Cloud API (mode={}) pour {}", wa.getOtpDeliveryMode(), masked);
        } catch (RestClientResponseException ex) {
            log.error("Echec appel WhatsApp Cloud API (HTTP {}): {}", ex.getStatusCode().value(), ex.getResponseBodyAsString());
            throw new DomainException(HttpStatus.BAD_GATEWAY, "OTP_DELIVERY_FAILED", "Envoi OTP WhatsApp temporairement indisponible");
        } catch (RestClientException ex) {
            log.error("Echec appel WhatsApp Cloud API : {}", ex.getMessage());
            throw new DomainException(HttpStatus.BAD_GATEWAY, "OTP_DELIVERY_FAILED", "Envoi OTP WhatsApp temporairement indisponible");
        }
    }
}
