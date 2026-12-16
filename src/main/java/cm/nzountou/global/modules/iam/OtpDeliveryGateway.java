package cm.nzountou.global.modules.iam;

public interface OtpDeliveryGateway {
    void sendOtp(String phoneE164, String otpCode);
}
