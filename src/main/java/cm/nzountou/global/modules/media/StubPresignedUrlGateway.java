package cm.nzountou.global.modules.media;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class StubPresignedUrlGateway implements PresignedUrlGateway {

    @Override
    public String presignQuarantinePut(String storageKey, String contentType) {
        return "https://minio-test.local/nzountou-quarantine/" + storageKey;
    }
}
