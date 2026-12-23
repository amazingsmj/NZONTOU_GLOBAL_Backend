package cm.nzountou.global.modules.iam;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNormalizerTest {

    @Test
    void normalizesCameroonLocalAndInternationalFormatsToE164() {
        assertThat(PhoneNormalizer.normalize("655190279")).isEqualTo("+237655190279");
        assertThat(PhoneNormalizer.normalize("655 19-02-79")).isEqualTo("+237655190279");
        assertThat(PhoneNormalizer.normalize("237655190279")).isEqualTo("+237655190279");
        assertThat(PhoneNormalizer.normalize("00237655190279")).isEqualTo("+237655190279");
        assertThat(PhoneNormalizer.normalize("+237655190279")).isEqualTo("+237655190279");
        assertThat(PhoneNormalizer.normalize("6551027")).isEqualTo("6551027");
    }

    @Test
    void authDtosNormalizeCameroonPhoneInCompactConstructors() {
        assertThat(new AuthDtos.OtpRequest("655190279").phoneE164()).isEqualTo("+237655190279");
        assertThat(new AuthDtos.OtpVerifyRequest("655 19 02 79", "123456", "Test", "Yaoundé", AuthSurface.WEB_PUBLIC).phoneE164())
                .isEqualTo("+237655190279");
    }
}
