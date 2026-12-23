package cm.nzountou.global.modules.iam;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class LoggingOtpDeliveryGatewayTest {

    @Test
    void enablesDevOtpLoggingOnlyInDevProfile() {
        MockEnvironment devEnv = new MockEnvironment().withProperty("spring.profiles.active", "dev");
        devEnv.setActiveProfiles("dev");
        LoggingOtpDeliveryGateway devGateway = new LoggingOtpDeliveryGateway(devEnv);
        assertThat(devGateway.isDevLogEnabled()).isTrue();

        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod-ovh");
        LoggingOtpDeliveryGateway prodGateway = new LoggingOtpDeliveryGateway(prodEnv);
        assertThat(prodGateway.isDevLogEnabled()).isFalse();

        MockEnvironment testEnv = new MockEnvironment();
        testEnv.setActiveProfiles("test");
        LoggingOtpDeliveryGateway testGateway = new LoggingOtpDeliveryGateway(testEnv);
        assertThat(testGateway.isDevLogEnabled()).isFalse();
    }
}
