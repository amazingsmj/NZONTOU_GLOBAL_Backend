package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.config.NzountouProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WhatsAppCloudOtpDeliveryGatewayTest {

    @Test
    void shouldDispatchMetaGraphApiTemplateMessageAndHandleGatewayFailure() {
        NzountouProperties props = new NzountouProperties();
        props.getWhatsapp().setEnabled(true);
        props.getWhatsapp().setApiUrl("https://graph.facebook.com/v21.0");
        props.getWhatsapp().setPhoneNumberId("123456789");
        props.getWhatsapp().setAccessToken("secret-wa-token");
        props.getWhatsapp().setOtpTemplateName("nzountou_otp_auth");
        props.getWhatsapp().setOtpTemplateLang("fr");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        WhatsAppCloudOtpDeliveryGateway gateway = new WhatsAppCloudOtpDeliveryGateway(props, builder);

        server.expect(requestTo("https://graph.facebook.com/v21.0/123456789/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer secret-wa-token"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("237690112233"))
                .andExpect(jsonPath("$.template.name").value("nzountou_otp_auth"))
                .andExpect(jsonPath("$.template.components[0].parameters[0].text").value("482910"))
                .andRespond(withSuccess("{\"messages\":[{\"id\":\"wamid.test\"}]}", MediaType.APPLICATION_JSON));

        gateway.sendOtp("+237690112233", "482910");
        server.verify();

        // Erreur HTTP Meta API -> DomainException 502 BAD_GATEWAY
        server.reset();
        server.expect(requestTo("https://graph.facebook.com/v21.0/123456789/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("998877")))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> gateway.sendOtp("+237690112233", "998877"))
                .isInstanceOf(DomainException.class);
        server.verify();
    }

    @Test
    void shouldDispatchMetaGraphApiTextMessageInTextMode() {
        NzountouProperties props = new NzountouProperties();
        props.getWhatsapp().setEnabled(true);
        props.getWhatsapp().setApiUrl("https://graph.facebook.com/v21.0");
        props.getWhatsapp().setPhoneNumberId("123456789");
        props.getWhatsapp().setAccessToken("secret-wa-token");
        props.getWhatsapp().setOtpDeliveryMode("text");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        WhatsAppCloudOtpDeliveryGateway gateway = new WhatsAppCloudOtpDeliveryGateway(props, builder);

        server.expect(requestTo("https://graph.facebook.com/v21.0/123456789/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer secret-wa-token"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("237655190279"))
                .andExpect(jsonPath("$.type").value("text"))
                .andExpect(jsonPath("$.text.body").value(containsString("482910")))
                .andRespond(withSuccess("{\"messages\":[{\"id\":\"wamid.text\"}]}", MediaType.APPLICATION_JSON));

        gateway.sendOtp("+237655190279", "482910");
        server.verify();
    }

    @Test
    void shouldFailFastWhenEnabledWithoutCredentialsOrInsecureUrl() {
        NzountouProperties props = new NzountouProperties();
        props.getWhatsapp().setEnabled(true);
        assertThatThrownBy(() -> new WhatsAppCloudOtpDeliveryGateway(props, RestClient.builder()))
                .isInstanceOf(IllegalStateException.class);

        props.getWhatsapp().setPhoneNumberId("123456789");
        props.getWhatsapp().setAccessToken("secret-token");
        props.getWhatsapp().setApiUrl("http://localhost:9999");
        assertThatThrownBy(() -> new WhatsAppCloudOtpDeliveryGateway(props, RestClient.builder()))
                .isInstanceOf(IllegalStateException.class);
    }
}
