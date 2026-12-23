package cm.nzountou.global.modules.iam;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "nzountou.whatsapp.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingOtpDeliveryGateway implements OtpDeliveryGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingOtpDeliveryGateway.class);

    private final Environment environment;

    public LoggingOtpDeliveryGateway(Environment environment) {
        this.environment = environment;
    }

    boolean isDevLogEnabled() {
        return environment.acceptsProfiles(Profiles.of("dev"));
    }

    @Override
    public void sendOtp(String phoneE164, String otpCode) {
        String masked = phoneE164.length() > 4
                ? "***" + phoneE164.substring(phoneE164.length() - 4)
                : "***";
        if (isDevLogEnabled()) {
            log.info("[DEV-OTP] Numéro {} -> code OTP = {} (valable 5 min, WHATSAPP_ENABLED=false)", masked, otpCode);
        } else {
            log.info("OTP WhatsApp déclenché pour le numéro {}", masked);
        }
    }
}
