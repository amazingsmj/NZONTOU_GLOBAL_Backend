package cm.nzountou.global.common;

import cm.nzountou.global.config.NzountouProperties;
import cm.nzountou.global.modules.feed.PillarCode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PlatformController {

    private final NzountouProperties properties;

    public PlatformController(NzountouProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "nzountou-global-api", Instant.now());
    }

    @GetMapping("/meta/pillars")
    public List<PillarResponse> pillars() {
        return properties.getPillars().stream()
                .map(p -> new PillarResponse(
                        p.getCode(),
                        p.getLabel(),
                        p.getColorHex(),
                        p.getTagline(),
                        p.getFacebookUrl()
                ))
                .toList();
    }

    public record HealthResponse(String status, String service, Instant timestamp) {}

    public record PillarResponse(
            PillarCode code,
            String label,
            String colorHex,
            String tagline,
            String facebookUrl
    ) {}
}
