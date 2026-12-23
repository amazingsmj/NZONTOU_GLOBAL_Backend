package cm.nzountou.global.modules.media;

import cm.nzountou.global.config.NzountouProperties;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@Profile("!test")
public class MinioPresignedUrlGateway implements PresignedUrlGateway {

    private final MinioClient minioClient;
    private final String quarantineBucket;
    private final String publicBucket;
    private final String vaultBucket;

    public MinioPresignedUrlGateway(NzountouProperties properties) {
        String publicEndpoint = properties.getMinio().getPublicEndpoint();
        String signingEndpoint = (publicEndpoint != null && !publicEndpoint.isBlank())
                ? publicEndpoint
                : properties.getMinio().getEndpoint();
        this.minioClient = MinioClient.builder()
                .endpoint(signingEndpoint)
                .region("us-east-1")
                .credentials(properties.getMinio().getAccessKey(), properties.getMinio().getSecretKey())
                .build();
        this.quarantineBucket = properties.getMinio().getBucketQuarantine();
        this.publicBucket = properties.getMinio().getBucketPublic();
        this.vaultBucket = properties.getMinio().getBucketVault();
    }

    @Override
    public String presignQuarantinePut(String storageKey, String contentType) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT)
                            .bucket(quarantineBucket)
                            .object(storageKey)
                            .expiry(10, TimeUnit.MINUTES)
                            .extraHeaders(Map.of("Content-Type", contentType))
                            .build()
            );
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de générer l'URL pré-signée MinIO", e);
        }
    }

    @Override
    public String presignDownloadGet(VisibilityLevel visibility, String storageKey, int expirySeconds) {
        String bucket = (visibility == VisibilityLevel.PRIVATE_VAULT) ? vaultBucket : publicBucket;
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(bucket)
                            .object(storageKey)
                            .expiry(expirySeconds, TimeUnit.SECONDS)
                            .build()
            );
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de générer l'URL pré-signée de lecture MinIO", e);
        }
    }
}
