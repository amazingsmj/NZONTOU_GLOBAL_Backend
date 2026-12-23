package cm.nzountou.global.config;

import cm.nzountou.global.modules.feed.PillarCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "nzountou")
public class NzountouProperties {

    @Valid
    private Minio minio = new Minio();

    @Valid
    private Security security = new Security();

    @Valid
    @NotEmpty
    private List<PillarMeta> pillars = new ArrayList<>();

    @Valid
    private Whatsapp whatsapp = new Whatsapp();

    @Valid
    private Outbox outbox = new Outbox();

    @Valid
    private DevBootstrap devBootstrap = new DevBootstrap();

    @Valid
    private Ai ai = new Ai();

    public Minio getMinio() { return minio; }
    public void setMinio(Minio minio) { this.minio = minio; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public List<PillarMeta> getPillars() { return pillars; }
    public void setPillars(List<PillarMeta> pillars) { this.pillars = pillars; }
    public Whatsapp getWhatsapp() { return whatsapp; }
    public void setWhatsapp(Whatsapp whatsapp) { this.whatsapp = whatsapp; }
    public Outbox getOutbox() { return outbox; }
    public void setOutbox(Outbox outbox) { this.outbox = outbox; }
    public DevBootstrap getDevBootstrap() { return devBootstrap; }
    public void setDevBootstrap(DevBootstrap devBootstrap) { this.devBootstrap = devBootstrap; }
    public Ai getAi() { return ai; }
    public void setAi(Ai ai) { this.ai = ai; }

    public static class Minio {
        @NotBlank private String endpoint;
        private String publicEndpoint;
        @NotBlank private String accessKey;
        @NotBlank private String secretKey;
        @NotBlank private String bucketQuarantine;
        @NotBlank private String bucketPublic;
        @NotBlank private String bucketVault;

        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getPublicEndpoint() { return publicEndpoint; }
        public void setPublicEndpoint(String publicEndpoint) { this.publicEndpoint = publicEndpoint; }
        public String getAccessKey() { return accessKey; }
        public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
        public String getSecretKey() { return secretKey; }
        public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
        public String getBucketQuarantine() { return bucketQuarantine; }
        public void setBucketQuarantine(String bucketQuarantine) { this.bucketQuarantine = bucketQuarantine; }
        public String getBucketPublic() { return bucketPublic; }
        public void setBucketPublic(String bucketPublic) { this.bucketPublic = bucketPublic; }
        public String getBucketVault() { return bucketVault; }
        public void setBucketVault(String bucketVault) { this.bucketVault = bucketVault; }

        @Override
        public String toString() {
            return "Minio{endpoint='" + endpoint + "', publicEndpoint='" + publicEndpoint + "', accessKey='***', secretKey='***'}";
        }
    }

    public static class Security {
        @NotBlank
        @Size(min = 32, message = "JWT_SECRET doit faire au moins 32 caractères")
        private String jwtSecret;

        @NotBlank
        @Size(min = 32, message = "OTP_HMAC_SECRET doit faire au moins 32 caractères")
        private String otpHmacSecret;

        @NotBlank
        @Size(min = 32, message = "TOTP_ENCRYPTION_SECRET doit faire au moins 32 caractères")
        private String totpEncryptionSecret;

        @NotBlank
        @Size(min = 32, message = "WORKER_HMAC_SECRET doit faire au moins 32 caractères")
        private String workerHmacSecret;

        @NotEmpty
        private List<String> allowedOrigins = new ArrayList<>();

        private boolean devAllowNoTotp = false;

        public String getJwtSecret() { return jwtSecret; }
        public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
        public String getOtpHmacSecret() { return otpHmacSecret; }
        public void setOtpHmacSecret(String otpHmacSecret) { this.otpHmacSecret = otpHmacSecret; }
        public String getTotpEncryptionSecret() { return totpEncryptionSecret; }
        public void setTotpEncryptionSecret(String totpEncryptionSecret) { this.totpEncryptionSecret = totpEncryptionSecret; }
        public String getWorkerHmacSecret() { return workerHmacSecret; }
        public void setWorkerHmacSecret(String workerHmacSecret) { this.workerHmacSecret = workerHmacSecret; }
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
        public boolean isDevAllowNoTotp() { return devAllowNoTotp; }
        public void setDevAllowNoTotp(boolean devAllowNoTotp) { this.devAllowNoTotp = devAllowNoTotp; }

        @Override
        public String toString() {
            return "Security{jwtSecret='***', otpHmacSecret='***', totpEncryptionSecret='***', workerHmacSecret='***', devAllowNoTotp=" + devAllowNoTotp + ", allowedOrigins=" + allowedOrigins + "}";
        }
    }

    public static class PillarMeta {
        @NotNull private PillarCode code;
        @NotBlank private String label;
        @NotBlank private String colorHex;
        @NotBlank private String tagline;
        private String facebookUrl = "";

        public PillarCode getCode() { return code; }
        public void setCode(PillarCode code) { this.code = code; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getColorHex() { return colorHex; }
        public void setColorHex(String colorHex) { this.colorHex = colorHex; }
        public String getTagline() { return tagline; }
        public void setTagline(String tagline) { this.tagline = tagline; }
        public String getFacebookUrl() { return facebookUrl; }
        public void setFacebookUrl(String facebookUrl) { this.facebookUrl = facebookUrl; }
    }

    public static class Whatsapp {
        private boolean enabled = false;
        @NotBlank private String apiUrl = "https://graph.facebook.com/v21.0";
        private String phoneNumberId = "";
        private String accessToken = "";
        @NotBlank private String otpTemplateName = "nzountou_otp_auth";
        @NotBlank private String otpTemplateLang = "fr";
        @NotBlank private String otpDeliveryMode = "template";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getApiUrl() { return apiUrl; }
        public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
        public String getPhoneNumberId() { return phoneNumberId; }
        public void setPhoneNumberId(String phoneNumberId) { this.phoneNumberId = phoneNumberId; }
        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
        public String getOtpTemplateName() { return otpTemplateName; }
        public void setOtpTemplateName(String otpTemplateName) { this.otpTemplateName = otpTemplateName; }
        public String getOtpTemplateLang() { return otpTemplateLang; }
        public void setOtpTemplateLang(String otpTemplateLang) { this.otpTemplateLang = otpTemplateLang; }
        public String getOtpDeliveryMode() { return otpDeliveryMode; }
        public void setOtpDeliveryMode(String otpDeliveryMode) { this.otpDeliveryMode = otpDeliveryMode; }

        @Override
        public String toString() {
            return "Whatsapp{enabled=" + enabled + ", apiUrl='" + apiUrl + "', phoneNumberId='" + phoneNumberId + "', accessToken='***'}";
        }
    }

    public static class Outbox {
        private long pollMs = 5000L;
        @NotBlank private String streamP0 = "nzountou:stream:p0";
        @NotBlank private String streamP1 = "nzountou:stream:p1";
        @NotBlank private String streamP2 = "nzountou:stream:p2";

        public long getPollMs() { return pollMs; }
        public void setPollMs(long pollMs) { this.pollMs = pollMs; }
        public String getStreamP0() { return streamP0; }
        public void setStreamP0(String streamP0) { this.streamP0 = streamP0; }
        public String getStreamP1() { return streamP1; }
        public void setStreamP1(String streamP1) { this.streamP1 = streamP1; }
        public String getStreamP2() { return streamP2; }
        public void setStreamP2(String streamP2) { this.streamP2 = streamP2; }
    }

    public static class DevBootstrap {
        private boolean enabled = false;
        private String username = "Smj";
        private String phoneE164 = "+23765510279";
        private String password = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPhoneE164() { return phoneE164; }
        public void setPhoneE164(String phoneE164) { this.phoneE164 = phoneE164; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        @Override
        public String toString() {
            return "DevBootstrap{enabled=" + enabled + ", username='" + username + "', phoneE164='" + phoneE164 + "', password='***'}";
        }
    }

    public static class Ai {
        private String geminiApiKey = "";
        @NotBlank private String geminiModel = "gemini-3.5-flash-lite";
        @NotBlank private String geminiApiBaseUrl = "https://generativelanguage.googleapis.com";

        public String getGeminiApiKey() { return geminiApiKey; }
        public void setGeminiApiKey(String geminiApiKey) { this.geminiApiKey = geminiApiKey; }
        public String getGeminiModel() { return geminiModel; }
        public void setGeminiModel(String geminiModel) { this.geminiModel = geminiModel; }
        public String getGeminiApiBaseUrl() { return geminiApiBaseUrl; }
        public void setGeminiApiBaseUrl(String geminiApiBaseUrl) { this.geminiApiBaseUrl = geminiApiBaseUrl; }

        @Override
        public String toString() {
            return "Ai{geminiModel='" + geminiModel + "', geminiApiKey='***'}";
        }
    }
}
