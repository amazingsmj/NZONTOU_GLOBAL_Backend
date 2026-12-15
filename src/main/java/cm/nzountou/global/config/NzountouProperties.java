package cm.nzountou.global.config;

import cm.nzountou.global.domain.enums.PillarCode;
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

    public Minio getMinio() { return minio; }
    public void setMinio(Minio minio) { this.minio = minio; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public List<PillarMeta> getPillars() { return pillars; }
    public void setPillars(List<PillarMeta> pillars) { this.pillars = pillars; }

    public static class Minio {
        @NotBlank private String endpoint;
        @NotBlank private String accessKey;
        @NotBlank private String secretKey;
        @NotBlank private String bucketQuarantine;
        @NotBlank private String bucketPublic;
        @NotBlank private String bucketVault;

        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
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
            return "Minio{endpoint='" + endpoint + "', accessKey='***', secretKey='***'}";
        }
    }

    public static class Security {
        @NotBlank
        @Size(min = 32, message = "JWT_SECRET doit faire au moins 32 caractères")
        private String jwtSecret;

        @NotBlank
        @Size(min = 32, message = "OTP_HMAC_SECRET doit faire au moins 32 caractères")
        private String otpHmacSecret;

        @NotEmpty
        private List<String> allowedOrigins = new ArrayList<>();

        public String getJwtSecret() { return jwtSecret; }
        public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
        public String getOtpHmacSecret() { return otpHmacSecret; }
        public void setOtpHmacSecret(String otpHmacSecret) { this.otpHmacSecret = otpHmacSecret; }
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }

        @Override
        public String toString() {
            return "Security{jwtSecret='***', otpHmacSecret='***', allowedOrigins=" + allowedOrigins + "}";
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
}
