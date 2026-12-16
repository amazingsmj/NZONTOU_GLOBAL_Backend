package cm.nzountou.global.modules.iam;

public interface OtpStore {
    void storeOtpHash(String phoneE164, String otpHash);
    boolean verifyAndConsumeOtp(String phoneE164, String candidateHash);
}
