package cm.nzountou.global.modules.media;

import cm.nzountou.global.config.NzountouProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MinioPresignedUrlGatewayTest {

    private NzountouProperties buildProperties(String endpoint, String publicEndpoint) {
        NzountouProperties props = new NzountouProperties();
        props.getMinio().setEndpoint(endpoint);
        props.getMinio().setPublicEndpoint(publicEndpoint);
        props.getMinio().setAccessKey("test-access");
        props.getMinio().setSecretKey("test-secret");
        props.getMinio().setBucketQuarantine("nzountou-quarantine");
        props.getMinio().setBucketPublic("nzountou-public-media");
        props.getMinio().setBucketVault("nzountou-private-vault");
        return props;
    }

    @Test
    void usesPublicEndpointOfflineWhenConfigured() {
        NzountouProperties props = buildProperties("http://minio:9000", "http://localhost:9000");
        MinioPresignedUrlGateway gateway = new MinioPresignedUrlGateway(props);

        String url = gateway.presignQuarantinePut("immo/test.jpg", "image/jpeg");

        assertThat(url)
                .startsWith("http://localhost:9000/nzountou-quarantine/immo/test.jpg")
                .contains("X-Amz-Signature=");
    }

    @Test
    void fallsBackToInternalEndpointWhenPublicEndpointIsBlank() {
        NzountouProperties propsNull = buildProperties("http://minio:9000", null);
        MinioPresignedUrlGateway gatewayNull = new MinioPresignedUrlGateway(propsNull);
        assertThat(gatewayNull.presignQuarantinePut("immo/test.jpg", "image/jpeg"))
                .startsWith("http://minio:9000/nzountou-quarantine/immo/test.jpg")
                .contains("X-Amz-Signature=");

        NzountouProperties propsBlank = buildProperties("http://minio:9000", "   ");
        MinioPresignedUrlGateway gatewayBlank = new MinioPresignedUrlGateway(propsBlank);
        assertThat(gatewayBlank.presignQuarantinePut("immo/test.jpg", "image/jpeg"))
                .startsWith("http://minio:9000/nzountou-quarantine/immo/test.jpg")
                .contains("X-Amz-Signature=");
    }

    @Test
    void signsDownloadUrlOfflineForPrivateVaultAndPublicBuckets() {
        NzountouProperties props = buildProperties("http://minio:9000", "http://localhost:9000");
        MinioPresignedUrlGateway gateway = new MinioPresignedUrlGateway(props);

        String vaultUrl = gateway.presignDownloadGet(VisibilityLevel.PRIVATE_VAULT, "immo/1/tf.pdf", 300);
        assertThat(vaultUrl)
                .startsWith("http://localhost:9000/nzountou-private-vault/immo/1/tf.pdf")
                .contains("X-Amz-Signature=");

        String publicUrl = gateway.presignDownloadGet(VisibilityLevel.PUBLIC, "immo/1/photo.webp", 900);
        assertThat(publicUrl)
                .startsWith("http://localhost:9000/nzountou-public-media/immo/1/photo.webp")
                .contains("X-Amz-Signature=");
    }
}
