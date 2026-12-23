package cm.nzountou.global.modules.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AiDtos {

    private AiDtos() {
    }

    public record ExtractOfferRequest(
            @NotBlank @Size(max = 4000) String rawText
    ) {}

    public record ExtractedOfferResponse(
            String pillar,
            String category,
            String title,
            String summary,
            Long priceFcfa,
            Long commissionFcfa,
            String city,
            String neighborhood,
            List<String> highlights,
            String source
    ) {}
}
