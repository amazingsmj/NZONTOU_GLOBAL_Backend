package cm.nzountou.global.modules.media;

public interface PresignedUrlGateway {
    String presignQuarantinePut(String storageKey, String contentType);
}
