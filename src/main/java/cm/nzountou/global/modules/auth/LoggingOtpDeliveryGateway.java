package cm.nzountou.global.modules.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Passerelle par défaut en dev/test : enregistre l'envoi WhatsApp dans les logs sans jamais journaliser le code OTP.
 * Sera remplacée / complétée par le client Meta WhatsApp Business Cloud API lors de l'intégration passerelle.
 */
@Component
public class LoggingOtpDeliveryGateway implements OtpDeliveryGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingOtpDeliveryGateway.class);

    @Override
    public void sendOtp(String phoneE164, String otpCode) {
        String masked = phoneE164.length() > 4
                ? "***" + phoneE164.substring(phoneE164.length() - 4)
                : "***";
        log.info("OTP WhatsApp déclenché pour le numéro {}", masked);
    }
}
