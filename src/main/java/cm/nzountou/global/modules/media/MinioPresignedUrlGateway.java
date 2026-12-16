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

    public MinioPresignedUrlGateway(NzountouProperties properties) {
        this.minioClient = MinioClient.builder()
                .endpoint(properties.getMinio().getEndpoint())
                .credentials(properties.getMinio().getAccessKey(), properties.getMinio().getSecretKey())
                .build();
        this.quarantineBucket = properties.getMinio().getBucketQuarantine();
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
}
