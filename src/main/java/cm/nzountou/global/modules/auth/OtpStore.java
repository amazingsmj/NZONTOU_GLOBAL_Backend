package cm.nzountou.global.modules.auth;

public interface OtpStore {
    /** Enregistre un hash d'OTP avec TTL et applique le rate-limit par numéro. */
    void storeOtpHash(String phoneE164, String otpHash);

    /** Vérifie le hash d'OTP (max 5 essais avant invalidation atomique). */
    boolean verifyAndConsumeOtp(String phoneE164, String candidateHash);
}
