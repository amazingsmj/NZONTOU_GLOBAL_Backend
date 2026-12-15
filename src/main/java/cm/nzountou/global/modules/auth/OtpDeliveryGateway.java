package cm.nzountou.global.modules.auth;

public interface OtpDeliveryGateway {
    void sendOtp(String phoneE164, String otpCode);
}
