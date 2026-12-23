package cm.nzountou.global.modules.ai;

import cm.nzountou.global.config.NzountouProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AiOfferExtractionServiceTest {

    @Test
    void callsGeminiInteractionsApiAndFallsBackToHeuristicOnError() {
        NzountouProperties props = new NzountouProperties();
        props.getAi().setGeminiApiKey("fake-test-gemini-key");
        props.getAi().setGeminiModel("gemini-3.5-flash-lite");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AiOfferExtractionService service = new AiOfferExtractionService(props, builder, new ObjectMapper());

        String geminiResponse = """
                {
                  "outputs": [
                    {
                      "type": "text",
                      "text": "{\\"pillar\\":\\"AUTO\\",\\"category\\":\\"VTC_YANGO\\",\\"title\\":\\"Toyota Corolla 2017 Yango\\",\\"summary\\":\\"Volant direct moteur non ouvert\\",\\"price_fcfa\\":4200000,\\"commission_fcfa\\":200000,\\"city\\":\\"Douala\\",\\"neighborhood\\":\\"Bonapriso\\",\\"highlights\\":[\\"LHD\\",\\"Moteur non ouvert\\"]}"
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/interactions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "fake-test-gemini-key"))
                .andRespond(withSuccess(geminiResponse, MediaType.APPLICATION_JSON));

        AiDtos.ExtractedOfferResponse ok = service.extract("Toyota Corolla 2017 Yango Douala 4.2M FCFA");
        server.verify();
        assertThat(ok.source()).isEqualTo("GEMINI");
        assertThat(ok.pillar()).isEqualTo("AUTO");
        assertThat(ok.category()).isEqualTo("VTC_YANGO");
        assertThat(ok.priceFcfa()).isEqualTo(4_200_000L);
        assertThat(ok.city()).isEqualTo("Douala");

        // Fallback heuristique si Gemini retourne 502
        server.reset();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/interactions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        AiDtos.ExtractedOfferResponse fallback = service.extract("Terrain titré 500m2 à Odza Yaoundé 25M FCFA");
        server.verify();
        assertThat(fallback.source()).isEqualTo("HEURISTIC_FALLBACK");
        assertThat(fallback.pillar()).isEqualTo("IMMO");
        assertThat(fallback.priceFcfa()).isEqualTo(25_000_000L);
    }

    @Test
    void rejectsLegacyGeminiModels() {
        NzountouProperties props = new NzountouProperties();
        props.getAi().setGeminiApiKey("fake-key");
        props.getAi().setGeminiModel("gemini-2.0-flash");

        assertThatThrownBy(() -> new AiOfferExtractionService(props, RestClient.builder(), new ObjectMapper()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
